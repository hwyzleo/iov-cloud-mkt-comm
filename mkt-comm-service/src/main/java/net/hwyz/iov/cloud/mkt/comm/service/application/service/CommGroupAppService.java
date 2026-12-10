package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommGroupCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupMemberView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupRelation;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupJoinRequestRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 群组应用服务（MKT-COMM-DSN-CR-002 US-027 / US-028 / US-031 / US-032 / US-033）。
 * <p>
 * 群组作为 mkt-comm 内部子域：用户端浏览/群内信息流/群内置顶；运营端建群/编辑/封群/解封/强制解散；
 * 车友群车系经 EDD-MDM 只读引用；列表查询全部物理分页；成员上限在事务内原子校验。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommGroupAppService {

    private final CommGroupRepository groupRepository;
    private final CommGroupMemberRepository memberRepository;
    private final CommGroupJoinRequestRepository joinRequestRepository;
    private final CommPostRepository postRepository;
    private final CommPostAppService postAppService;
    private final CommVehicleSeriesGateway vehicleSeriesGateway;
    private final CommGroupPolicy groupPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final CommAuthorResolver authorResolver;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 群组列表（US-028：正常群组 + 类型筛选 + 关键词搜索，排除私密群，物理分页）
     *
     * @param viewer  当前用户（可空）
     * @param type    群组类型（可空）
     * @param keyword 关键词（可空）
     * @param page    页码
     * @param size    页大小
     * @return 群组分页
     */
    public CommPageView<CommGroupView> list(String viewer, String type, String keyword, Integer page, Integer size) {
        GroupType groupType = CommGuard.parseEnum(type, GroupType.class, null, "type");
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommGroup> result = groupRepository.search(CommGroupQuery.builder()
                .groupType(groupType)
                .status(GroupStatus.NORMAL)
                .keyword(CommGuard.optionalText(keyword, "关键词", 64))
                .includePrivate(false)
                .page(paging[0])
                .size(paging[1])
                .build());
        List<CommGroupView> views = toViews(result.getItems(), viewer);
        return CommPageView.of(views, result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 群组详情（US-028：成员数、加入方式、当前用户关系与角色）
     *
     * @param viewer  当前用户（可空）
     * @param groupId 群组标识
     * @return 群组视图
     */
    public CommGroupView detail(String viewer, String groupId) {
        CommGroup group = groupPolicy.requireViewable(CommGuard.requireText(groupId, "群组标识", 64));
        return toDetail(group, viewer);
    }

    /**
     * 成员列表（US-030：仅群成员，物理分页，群主优先）
     *
     * @param viewer  当前用户
     * @param groupId 群组标识
     * @param page    页码
     * @param size    页大小
     * @return 成员分页
     */
    public CommPageView<CommGroupMemberView> members(String viewer, String groupId, Integer page, Integer size) {
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        groupPolicy.requireViewable(groupIdValue);
        String userId = CommGuard.requireUserId(viewer);
        groupPolicy.requireMember(groupIdValue, userId);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommGroupMember> result = memberRepository.search(groupIdValue,
                GroupMemberStatus.NORMAL, paging[0], paging[1]);
        Instant now = Instant.now(commClock);
        List<CommGroupMemberView> views = result.getItems().stream()
                .map(member -> CommViewAssembler.toGroupMemberView(member, now))
                .collect(Collectors.toList());
        return CommPageView.of(views, result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 群内信息流（US-031 修订 / MKT-COMM-DSN-CR-005 §17.4：公开只读，物理分页，群内置顶优先）
     * <p>
     * 仅校验群存在且未解散，允许匿名与非成员读取；写操作仍要求群成员及对应角色。
     *
     * @param viewer  当前用户（可为空：匿名只读）
     * @param groupId 群组标识
     * @param page    页码
     * @param size    页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> posts(String viewer, String groupId, Integer page, Integer size) {
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        groupPolicy.requireViewable(groupIdValue);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .groupId(groupIdValue)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(postAppService.toViews(result.getItems(), viewer,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 群内发帖（US-031：复用发帖，挂 group_id，仍走先审后发）
     *
     * @param viewer  当前用户
     * @param groupId 群组标识
     * @param cmd     发帖命令
     * @return 帖子视图
     */
    public CommPostView createPost(String viewer, String groupId, CommPostCmd cmd) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        groupPolicy.requireCanPublishInGroup(groupIdValue, userId);
        return postAppService.create(CommPostCmd.builder()
                .content(cmd.getContent())
                .images(cmd.getImages())
                .groupId(groupIdValue)
                .operator(userId)
                .build());
    }

    /**
     * 群内置顶 / 取消置顶（US-032：群主/管理员）
     *
     * @param viewer  当前用户
     * @param groupId 群组标识
     * @param postId  帖子标识
     * @param pinned  是否置顶
     */
    @Transactional(rollbackFor = Exception.class)
    public void pin(String viewer, String groupId, String postId, boolean pinned) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String postIdValue = CommGuard.requireText(postId, "帖子标识", 64);
        groupPolicy.requireActive(groupIdValue);
        groupPolicy.requireManager(groupIdValue, userId);
        CommPost post = requireGroupPost(groupIdValue, postIdValue);
        if (!post.getStatus().visible()) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT,
                    "仅已发布帖子可置顶: " + post.getStatus());
        }
        Instant now = Instant.now(commClock);
        if (postRepository.updateGroupPinned(postIdValue, groupIdValue, pinned, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子状态已被修改，请刷新后重试");
        }
        log.info("群内置顶变更: groupId={}, postId={}, pinned={}, operator={}",
                groupIdValue, postIdValue, pinned, userId);
    }

    /**
     * 删除群内帖子（US-032：复用内容管理/下架语义）
     *
     * @param viewer  当前用户
     * @param groupId 群组标识
     * @param postId  帖子标识
     */
    @Transactional(rollbackFor = Exception.class)
    public void removePost(String viewer, String groupId, String postId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String postIdValue = CommGuard.requireText(postId, "帖子标识", 64);
        groupPolicy.requireActive(groupIdValue);
        groupPolicy.requireManager(groupIdValue, userId);
        CommPost post = requireGroupPost(groupIdValue, postIdValue);
        if (post.getStatus() == PostStatus.PUBLISHED) {
            postAppService.offline(postIdValue, userId);
        } else if (post.getStatus() != PostStatus.DELETED) {
            postAppService.forceDelete(postIdValue, userId);
        }
        log.info("群内帖子删除: groupId={}, postId={}, operator={}", groupIdValue, postIdValue, userId);
    }

    /**
     * 运营建群（US-027）
     *
     * @param cmd 建群命令
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView create(CommGroupCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        GroupType groupType = requireGroupType(cmd.getGroupType());
        GroupJoinMode joinMode = requireJoinMode(cmd.getJoinMode());
        String name = CommGuard.requireText(cmd.getName(), "群组名称", 64);
        String description = CommGuard.optionalText(cmd.getDescription(), "群组简介", 255);
        String avatar = CommGuard.optionalText(cmd.getAvatar(), "封面地址", 512);
        String vehicleSeriesId = resolveVehicleSeriesForWrite(groupType, cmd.getVehicleSeriesId());
        int memberLimit = resolveMemberLimit(cmd.getMemberLimit(), 0);
        String ownerId = StringUtils.hasText(cmd.getOwnerId())
                ? CommGuard.requireText(cmd.getOwnerId(), "群主标识", 64) : operator;
        // 显式指定群主时要求真实账号（fail-closed）：未命中与 CIAM 降级一律拒绝，避免把脏 userId 写成群主
        CommUserRef owner = null;
        if (StringUtils.hasText(cmd.getOwnerId())) {
            Map<String, CommUserRef> owners = authorResolver.resolve(List.of(ownerId));
            owner = owners == null ? null : owners.get(ownerId);
            if (owner == null) {
                throw new CommException(CommErrorCode.COMM_GROUP_OWNER_NOT_FOUND,
                        "群主账号不存在或账号服务不可用: " + ownerId);
            }
        }
        Instant now = Instant.now(commClock);
        CommGroup group = CommGroup.builder()
                .groupId(CommIdGenerator.groupId())
                .name(name)
                .groupType(groupType)
                .vehicleSeriesId(vehicleSeriesId)
                .description(description)
                .avatar(avatar)
                .joinMode(joinMode)
                .memberLimit(memberLimit)
                .memberCount(0)
                .ownerId(ownerId)
                .status(GroupStatus.NORMAL)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        groupRepository.insert(group);
        if (groupRepository.reserveMemberSlot(group.getGroupId(), operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_GROUP_FULL, "群成员已达上限，无法完成建群");
        }
        memberRepository.insert(CommGroupMember.builder()
                .memberId(CommIdGenerator.groupMemberId())
                .groupId(group.getGroupId())
                .userId(ownerId)
                .role(GroupMemberRole.OWNER)
                .status(GroupMemberStatus.NORMAL)
                .joinedAt(now)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build());
        log.info("运营建群: groupId={}, groupType={}, joinMode={}, ownerId={}, operator={}",
                group.getGroupId(), groupType, joinMode, ownerId, operator);
        CommGroupView view = toDetail(group.toBuilder().memberCount(1).build(), operator);
        view.setOwnerName(owner == null ? null : displayName(owner.getNickname()));
        return view;
    }

    /**
     * 运营编辑群组（US-027 / US-033）
     *
     * @param cmd 编辑命令
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView update(CommGroupCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String groupId = CommGuard.requireText(cmd.getGroupId(), "群组标识", 64);
        CommGroup existing = groupPolicy.requireActive(groupId);
        GroupType groupType = requireGroupType(cmd.getGroupType());
        GroupJoinMode joinMode = requireJoinMode(cmd.getJoinMode());
        String name = CommGuard.requireText(cmd.getName(), "群组名称", 64);
        String description = CommGuard.optionalText(cmd.getDescription(), "群组简介", 255);
        String avatar = CommGuard.optionalText(cmd.getAvatar(), "封面地址", 512);
        String vehicleSeriesId = resolveVehicleSeriesForWrite(groupType, cmd.getVehicleSeriesId());
        int memberLimit = resolveMemberLimit(cmd.getMemberLimit(),
                existing.getMemberCount() == null ? 0 : existing.getMemberCount());
        Instant now = Instant.now(commClock);
        CommGroup update = existing.toBuilder()
                .groupType(groupType)
                .joinMode(joinMode)
                .name(name)
                .description(description)
                .avatar(avatar)
                .vehicleSeriesId(vehicleSeriesId)
                .memberLimit(memberLimit)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        if (groupRepository.updateProfile(update, operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "群组状态已被修改，请刷新后重试");
        }
        log.info("运营编辑群组: groupId={}, operator={}", groupId, operator);
        return toDetail(groupRepository.findByGroupId(groupId).orElse(update), operator);
    }

    /**
     * 运营群组管理列表（US-033：按类型/状态筛选，物理分页）
     *
     * @param type    类型（可空）
     * @param status  状态（可空）
     * @param keyword 关键词（可空）
     * @param page    页码
     * @param size    页大小
     * @return 群组分页
     */
    public CommPageView<CommGroupView> mptList(String type, String status, String keyword,
                                               Integer page, Integer size) {
        GroupType groupType = CommGuard.parseEnum(type, GroupType.class, null, "type");
        GroupStatus groupStatus = CommGuard.parseEnum(status, GroupStatus.class, null, "status");
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommGroup> result = groupRepository.search(CommGroupQuery.builder()
                .groupType(groupType)
                .status(groupStatus)
                .keyword(CommGuard.optionalText(keyword, "关键词", 64))
                .includePrivate(true)
                .page(paging[0])
                .size(paging[1])
                .build());
        List<CommGroupView> views = toViews(result.getItems(), null);
        fillOwnerNames(views);
        return CommPageView.of(views, result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 批量回填群主昵称（运营端列表；SEC-CIAM 只读引用，不可用时保持空，不阻断列表）
     *
     * @param views 群组视图列表
     */
    private void fillOwnerNames(List<CommGroupView> views) {
        if (views == null || views.isEmpty()) {
            return;
        }
        Map<String, CommUserRef> owners = authorResolver.resolve(views.stream()
                .map(CommGroupView::getOwnerId)
                .collect(Collectors.toList()));
        if (owners == null || owners.isEmpty()) {
            return;
        }
        for (CommGroupView view : views) {
            CommUserRef owner = owners.get(view.getOwnerId());
            if (owner != null) {
                view.setOwnerName(displayName(owner.getNickname()));
            }
        }
    }

    private String displayName(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /**
     * 封群（US-033：禁止新成员加入与群内新增内容，存量可查看）
     *
     * @param groupId  群组标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void ban(String groupId, String operator) {
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommGroup group = groupPolicy.requireActive(groupIdValue);
        if (group.banned()) {
            return;
        }
        if (groupRepository.updateStatus(groupIdValue, List.of(GroupStatus.NORMAL),
                GroupStatus.BANNED, operatorValue, Instant.now(commClock)) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "群组状态已被修改，请刷新后重试");
        }
        log.info("运营封群: groupId={}, operator={}", groupIdValue, operatorValue);
    }

    /**
     * 解封（US-033）
     *
     * @param groupId  群组标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void unban(String groupId, String operator) {
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommGroup group = groupPolicy.requireActive(groupIdValue);
        if (group.normal()) {
            return;
        }
        if (groupRepository.updateStatus(groupIdValue, List.of(GroupStatus.BANNED),
                GroupStatus.NORMAL, operatorValue, Instant.now(commClock)) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "群组状态已被修改，请刷新后重试");
        }
        log.info("运营解封群组: groupId={}, operator={}", groupIdValue, operatorValue);
    }

    /**
     * 强制解散（US-033：解除全部成员关系，记录运营操作）
     *
     * @param groupId  群组标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void forceDisband(String groupId, String operator) {
        disband(CommGuard.requireOperator(operator),
                CommGuard.requireText(groupId, "群组标识", 64), GroupMemberStatus.REMOVED);
    }

    /**
     * 群组内容管理（US-033：复用帖子审核/内容管理）
     *
     * @param groupId 群组标识
     * @param status  状态（可空）
     * @param page    页码
     * @param size    页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> mptPosts(String groupId, String status, Integer page, Integer size) {
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        groupPolicy.requireViewable(groupIdValue);
        PostStatus postStatus = CommGuard.parseEnum(status, PostStatus.class, null, "status");
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(postStatus)
                .groupId(groupIdValue)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(postAppService.toViews(result.getItems(), null,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 解散群组（状态置已解散 + 解除全部成员关系 + 通知成员）
     *
     * @param operator     操作人
     * @param groupId      群组标识
     * @param memberTarget 成员目标状态（主动解散 QUIT / 运营强制解散 REMOVED）
     */
    @Transactional(rollbackFor = Exception.class)
    public void disband(String operator, String groupId, GroupMemberStatus memberTarget) {
        CommGroup group = groupPolicy.requireActive(groupId);
        Instant now = Instant.now(commClock);
        List<String> memberIds = memberRepository.findActiveUserIds(groupId);
        memberRepository.releaseAll(groupId, memberTarget, operator, now);
        if (groupRepository.updateStatus(groupId, List.of(GroupStatus.NORMAL, GroupStatus.BANNED),
                GroupStatus.DISBANDED, operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "群组状态已被修改，请刷新后重试");
        }
        groupRepository.releaseMemberSlot(groupId,
                group.getMemberCount() == null ? 0 : group.getMemberCount(), operator, now);
        notificationDispatcher.notifyAll(memberIds, operator, NotificationType.GROUP_MEMBER_ACTION,
                groupId, "群组「" + group.getName() + "」已解散");
        log.info("群组解散: groupId={}, memberTarget={}, operator={}, memberCount={}",
                groupId, memberTarget, operator, memberIds.size());
    }

    private CommGroupView toDetail(CommGroup group, String viewer) {
        String vehicleSeriesName = group.getVehicleSeriesId() == null
                ? null : resolveSeriesName(group.getVehicleSeriesId());
        String relation = GroupRelation.NONE.name();
        String pendingRequestId = null;
        Instant mutedUntil = null;
        if (StringUtils.hasText(viewer)) {
            Optional<CommGroupMember> member = memberRepository.findByGroupAndUser(
                    group.getGroupId(), viewer);
            if (member.isPresent() && member.get().active()) {
                relation = relationOf(member.get().getRole());
                mutedUntil = member.get().getMutedUntil();
            } else {
                Optional<CommGroupJoinRequest> request = joinRequestRepository.findByGroupAndUser(
                        group.getGroupId(), viewer);
                if (request.isPresent() && request.get().pending()) {
                    relation = GroupRelation.PENDING.name();
                    pendingRequestId = request.get().getRequestId();
                }
            }
        }
        return CommViewAssembler.toGroupView(group, vehicleSeriesName, relation, pendingRequestId, mutedUntil);
    }

    private List<CommGroupView> toViews(List<CommGroup> groups, String viewer) {
        if (groups == null || groups.isEmpty()) {
            return List.of();
        }
        List<String> groupIds = groups.stream().map(CommGroup::getGroupId).collect(Collectors.toList());
        Map<String, CommGroupMember> members = new LinkedHashMap<>();
        Map<String, String> pendingRequests = new LinkedHashMap<>();
        if (StringUtils.hasText(viewer)) {
            memberRepository.findByUserAndGroupIds(viewer, groupIds)
                    .forEach(member -> members.put(member.getGroupId(), member));
            joinRequestRepository.findPendingByUserAndGroupIds(viewer, groupIds)
                    .forEach(request -> pendingRequests.put(request.getGroupId(), request.getRequestId()));
        }
        Map<String, String> seriesNames = resolveSeriesNames(groups);
        List<CommGroupView> views = new ArrayList<>(groups.size());
        for (CommGroup group : groups) {
            CommGroupMember member = members.get(group.getGroupId());
            String relation = GroupRelation.NONE.name();
            String pendingRequestId = null;
            Instant mutedUntil = null;
            if (member != null && member.active()) {
                relation = relationOf(member.getRole());
                mutedUntil = member.getMutedUntil();
            } else if (pendingRequests.containsKey(group.getGroupId())) {
                relation = GroupRelation.PENDING.name();
                pendingRequestId = pendingRequests.get(group.getGroupId());
            }
            views.add(CommViewAssembler.toGroupView(group, seriesNames.get(group.getVehicleSeriesId()),
                    relation, pendingRequestId, mutedUntil));
        }
        return views;
    }

    private String relationOf(GroupMemberRole role) {
        if (role == GroupMemberRole.OWNER) {
            return GroupRelation.OWNER.name();
        }
        if (role == GroupMemberRole.ADMIN) {
            return GroupRelation.ADMIN.name();
        }
        return GroupRelation.MEMBER.name();
    }

    private Map<String, String> resolveSeriesNames(Collection<CommGroup> groups) {
        Set<String> seriesIds = groups.stream()
                .map(CommGroup::getVehicleSeriesId)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, String> names = new LinkedHashMap<>();
        for (String seriesId : seriesIds) {
            String name = resolveSeriesName(seriesId);
            if (name != null) {
                names.put(seriesId, name);
            }
        }
        return names;
    }

    private String resolveSeriesName(String seriesId) {
        try {
            return vehicleSeriesGateway.findSeries(seriesId)
                    .map(series -> series.getName())
                    .orElse(null);
        } catch (CommException exception) {
            // 只读展示降级：主数据不可用时返回空展示名，不返回伪造数据（CR-002 修订补充 1）
            log.warn("车系展示名解析失败，降级为空: seriesId={}, code={}",
                    seriesId, exception.getErrorCode().getCode());
            return null;
        }
    }

    private String resolveVehicleSeriesForWrite(GroupType groupType, String vehicleSeriesId) {
        if (groupType.vehicleSeriesRequired()) {
            String seriesId = CommGuard.requireText(vehicleSeriesId, "绑定车系", 64);
            if (vehicleSeriesGateway.findSeries(seriesId).isEmpty()) {
                throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                        "绑定车系不存在: " + seriesId);
            }
            return seriesId;
        }
        if (StringUtils.hasText(vehicleSeriesId)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "兴趣圈不支持绑定车系");
        }
        return null;
    }

    private int resolveMemberLimit(Integer memberLimit, int currentMemberCount) {
        int limit = memberLimit == null ? properties.getGroupMemberLimitDefault() : memberLimit;
        if (limit <= 0 || limit > properties.getGroupMemberLimitMax()) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "成员上限必须在 1 到 " + properties.getGroupMemberLimitMax() + " 之间");
        }
        if (limit < currentMemberCount) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "成员上限不得小于当前成员数: " + currentMemberCount);
        }
        return limit;
    }

    private GroupType requireGroupType(GroupType groupType) {
        if (groupType == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "群组类型不能为空");
        }
        return groupType;
    }

    private GroupJoinMode requireJoinMode(GroupJoinMode joinMode) {
        if (joinMode == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "加入方式不能为空");
        }
        return joinMode;
    }

    private CommPost requireGroupPost(String groupId, String postId) {
        CommPost post = postRepository.findByPostId(postId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                        "帖子不存在: " + postId));
        if (!groupId.equals(post.getGroupId())) {
            throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                    "帖子不属于该群组: postId=" + postId);
        }
        return post;
    }
}

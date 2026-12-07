package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupJoinRequestRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * 群成员应用服务（MKT-COMM-DSN-CR-002 US-029 / US-030 / US-032）。
 * <p>
 * 加入按 join_mode 分流：自由加入立即入群；需审核生成申请（群主/管理员审批）；
 * 邀请制/私密本期拒绝自助加入（邀请链路后续 CR）；成员上限在事务内原子校验；
 * 群主退出前必须先转让或解散；群内禁言到期自动失效。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommGroupMemberAppService {

    private final CommGroupRepository groupRepository;
    private final CommGroupMemberRepository memberRepository;
    private final CommGroupJoinRequestRepository joinRequestRepository;
    private final CommGroupPolicy groupPolicy;
    private final CommBanPolicy banPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final CommGroupAppService groupAppService;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 加入 / 申请加入（US-029）
     *
     * @param viewer      当前用户
     * @param groupId     群组标识
     * @param applyReason 申请理由（审核制可空）
     * @return 群组视图（含当前用户关系）
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView join(String viewer, String groupId, String applyReason) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        banPolicy.requireCanInteract(userId);
        CommGroup group = groupPolicy.requireViewable(groupIdValue);
        if (group.banned()) {
            throw new CommException(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED, "群组已封禁，暂不允许加入");
        }
        Optional<CommGroupMember> existing = memberRepository.findByGroupAndUser(groupIdValue, userId);
        if (existing.isPresent() && existing.get().active()) {
            throw new CommException(CommErrorCode.COMM_GROUP_ALREADY_MEMBER, "已是群成员: " + groupIdValue);
        }
        if (!group.getJoinMode().selfJoinable()) {
            throw new CommException(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED,
                    "该群组加入方式不支持自助加入: " + group.getJoinMode());
        }
        Instant now = Instant.now(commClock);
        if (group.getJoinMode() == GroupJoinMode.FREE) {
            if (group.full()) {
                throw new CommException(CommErrorCode.COMM_GROUP_FULL, "群成员已达上限");
            }
            if (groupRepository.reserveMemberSlot(groupIdValue, userId, now) == 0) {
                CommGroup latest = groupPolicy.requireActive(groupIdValue);
                if (latest.banned() || !latest.normal()) {
                    throw new CommException(CommErrorCode.COMM_GROUP_JOIN_NOT_ALLOWED, "群组当前不允许加入");
                }
                throw new CommException(CommErrorCode.COMM_GROUP_FULL, "群成员已达上限");
            }
            try {
                addOrActivateMember(groupIdValue, userId, now);
            } catch (RuntimeException exception) {
                groupRepository.releaseMemberSlot(groupIdValue, 1, userId, now);
                throw exception;
            }
            log.info("自由加入群组: groupId={}, userId={}", groupIdValue, userId);
            return groupAppService.detail(userId, groupIdValue);
        }
        if (group.full()) {
            throw new CommException(CommErrorCode.COMM_GROUP_FULL, "群成员已达上限");
        }
        String reason = CommGuard.optionalText(applyReason, "申请理由", 255);
        Optional<CommGroupJoinRequest> request = joinRequestRepository.findByGroupAndUser(groupIdValue, userId);
        if (request.isPresent() && request.get().pending()) {
            log.info("重复提交入群申请，幂等返回: groupId={}, userId={}", groupIdValue, userId);
            return groupAppService.detail(userId, groupIdValue);
        }
        if (request.isPresent()) {
            joinRequestRepository.reopen(request.get().getRequestId(), reason, userId, now);
        } else {
            joinRequestRepository.insert(CommGroupJoinRequest.builder()
                    .requestId(CommIdGenerator.groupJoinRequestId())
                    .groupId(groupIdValue)
                    .userId(userId)
                    .status(GroupJoinRequestStatus.PENDING)
                    .applyReason(reason)
                    .createBy(userId)
                    .createTime(now)
                    .modifyBy(userId)
                    .modifyTime(now)
                    .build());
        }
        notificationDispatcher.notifyAll(memberRepository.findManagerUserIds(groupIdValue), userId,
                NotificationType.GROUP_JOIN_REQUEST, groupIdValue,
                "群组「" + group.getName() + "」有新的加入申请");
        log.info("提交入群申请: groupId={}, userId={}", groupIdValue, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 退出群组（US-029：群主必须先转让或解散）
     *
     * @param viewer  当前用户
     * @param groupId 群组标识
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView leave(String viewer, String groupId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        groupPolicy.requireActive(groupIdValue);
        CommGroupMember member = groupPolicy.requireMember(groupIdValue, userId);
        if (member.getRole() == GroupMemberRole.OWNER) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT,
                    "群主退出前必须先转让群主或解散群组");
        }
        Instant now = Instant.now(commClock);
        if (memberRepository.updateStatus(groupIdValue, userId, GroupMemberStatus.QUIT, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
        }
        groupRepository.releaseMemberSlot(groupIdValue, 1, userId, now);
        log.info("退出群组: groupId={}, userId={}", groupIdValue, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 移除成员（US-032：踢人）
     *
     * @param viewer       当前用户
     * @param groupId      群组标识
     * @param targetUserId 目标用户
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView removeMember(String viewer, String groupId, String targetUserId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String target = CommGuard.requireText(targetUserId, "目标用户", 64);
        CommGroup group = groupPolicy.requireActive(groupIdValue);
        CommGroupMember actor = groupPolicy.requireManager(groupIdValue, userId);
        CommGroupMember member = requireActiveMember(groupIdValue, target);
        requireOperable(actor, member);
        Instant now = Instant.now(commClock);
        if (memberRepository.updateStatus(groupIdValue, target, GroupMemberStatus.REMOVED, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
        }
        groupRepository.releaseMemberSlot(groupIdValue, 1, userId, now);
        notificationDispatcher.notify(target, userId, NotificationType.GROUP_MEMBER_ACTION,
                groupIdValue, "你已被移出群组「" + group.getName() + "」");
        log.info("移除群成员: groupId={}, target={}, operator={}", groupIdValue, target, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 群内禁言（US-032：到期自动解除）
     *
     * @param viewer          当前用户
     * @param groupId         群组标识
     * @param targetUserId    目标用户
     * @param durationMinutes 时长（分钟）
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView muteMember(String viewer, String groupId, String targetUserId, Integer durationMinutes) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String target = CommGuard.requireText(targetUserId, "目标用户", 64);
        CommGroup group = groupPolicy.requireActive(groupIdValue);
        CommGroupMember actor = groupPolicy.requireManager(groupIdValue, userId);
        CommGroupMember member = requireActiveMember(groupIdValue, target);
        requireOperable(actor, member);
        if (durationMinutes == null || durationMinutes <= 0
                || durationMinutes > properties.getGroupMuteMaxMinutes()) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "禁言时长必须在 1 到 " + properties.getGroupMuteMaxMinutes() + " 分钟之间");
        }
        Instant now = Instant.now(commClock);
        Instant mutedUntil = now.plusSeconds(durationMinutes * 60L);
        if (memberRepository.mute(groupIdValue, target, mutedUntil, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
        }
        notificationDispatcher.notify(target, userId, NotificationType.GROUP_MEMBER_ACTION,
                groupIdValue, "你在群组「" + group.getName() + "」被禁言至 " + mutedUntil);
        log.info("群内禁言: groupId={}, target={}, durationMinutes={}, operator={}",
                groupIdValue, target, durationMinutes, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 解除群内禁言（US-032）
     *
     * @param viewer       当前用户
     * @param groupId      群组标识
     * @param targetUserId 目标用户
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView unmuteMember(String viewer, String groupId, String targetUserId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String target = CommGuard.requireText(targetUserId, "目标用户", 64);
        groupPolicy.requireActive(groupIdValue);
        CommGroupMember actor = groupPolicy.requireManager(groupIdValue, userId);
        CommGroupMember member = requireActiveMember(groupIdValue, target);
        requireOperable(actor, member);
        Instant now = Instant.now(commClock);
        if (memberRepository.mute(groupIdValue, target, null, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
        }
        log.info("解除群禁言: groupId={}, target={}, operator={}", groupIdValue, target, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 任命管理员（US-030 / US-032）
     *
     * @param viewer       当前用户
     * @param groupId      群组标识
     * @param targetUserId 目标用户
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView grantAdmin(String viewer, String groupId, String targetUserId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String target = CommGuard.requireText(targetUserId, "目标用户", 64);
        groupPolicy.requireActive(groupIdValue);
        CommGroupMember actor = groupPolicy.requireManager(groupIdValue, userId);
        CommGroupMember member = requireActiveMember(groupIdValue, target);
        requireOperable(actor, member);
        if (member.getRole() == GroupMemberRole.OWNER) {
            throw new CommException(CommErrorCode.COMM_GROUP_PERMISSION_DENIED, "不能变更群主角色");
        }
        if (member.getRole() == GroupMemberRole.ADMIN) {
            return groupAppService.detail(userId, groupIdValue);
        }
        Instant now = Instant.now(commClock);
        if (memberRepository.updateRole(groupIdValue, target, GroupMemberRole.ADMIN, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
        }
        notificationDispatcher.notify(target, userId, NotificationType.GROUP_MEMBER_ACTION,
                groupIdValue, "你已被任命为群组管理员");
        log.info("任命群管理员: groupId={}, target={}, operator={}", groupIdValue, target, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 撤销管理员（US-030 / US-032）
     *
     * @param viewer       当前用户
     * @param groupId      群组标识
     * @param targetUserId 目标用户
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView revokeAdmin(String viewer, String groupId, String targetUserId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String target = CommGuard.requireText(targetUserId, "目标用户", 64);
        groupPolicy.requireActive(groupIdValue);
        CommGroupMember actor = groupPolicy.requireManager(groupIdValue, userId);
        CommGroupMember member = requireActiveMember(groupIdValue, target);
        requireOperable(actor, member);
        if (member.getRole() != GroupMemberRole.ADMIN) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "目标成员不是管理员");
        }
        Instant now = Instant.now(commClock);
        if (memberRepository.updateRole(groupIdValue, target, GroupMemberRole.MEMBER, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
        }
        notificationDispatcher.notify(target, userId, NotificationType.GROUP_MEMBER_ACTION,
                groupIdValue, "你的群组管理员身份已被撤销");
        log.info("撤销群管理员: groupId={}, target={}, operator={}", groupIdValue, target, userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 转让群主（US-032）
     *
     * @param viewer       当前用户
     * @param groupId      群组标识
     * @param targetUserId 目标用户
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView transferOwner(String viewer, String groupId, String targetUserId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String target = CommGuard.requireText(targetUserId, "目标用户", 64);
        CommGroup group = groupPolicy.requireActive(groupIdValue);
        groupPolicy.requireOwner(groupIdValue, userId);
        CommGroupMember member = requireActiveMember(groupIdValue, target);
        if (target.equals(userId)) {
            throw new CommException(CommErrorCode.COMM_SELF_OPERATION_NOT_ALLOWED, "不能转让给自己");
        }
        Instant now = Instant.now(commClock);
        if (groupRepository.updateOwner(groupIdValue, target, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "群组状态已被修改，请刷新后重试");
        }
        memberRepository.updateRole(groupIdValue, target, GroupMemberRole.OWNER, userId, now);
        memberRepository.updateRole(groupIdValue, userId, GroupMemberRole.ADMIN, userId, now);
        notificationDispatcher.notify(target, userId, NotificationType.GROUP_MEMBER_ACTION,
                groupIdValue, "你已成为群组「" + group.getName() + "」的群主");
        log.info("转让群主: groupId={}, from={}, to={}", groupIdValue, userId, target);
        return groupAppService.detail(userId, groupIdValue);
    }

    /**
     * 解散群组（US-032：仅群主）
     *
     * @param viewer  当前用户
     * @param groupId 群组标识
     */
    @Transactional(rollbackFor = Exception.class)
    public void disband(String viewer, String groupId) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        groupPolicy.requireActive(groupIdValue);
        groupPolicy.requireOwner(groupIdValue, userId);
        groupAppService.disband(userId, groupIdValue, GroupMemberStatus.QUIT);
        log.info("群主解散群组: groupId={}, operator={}", groupIdValue, userId);
    }

    /**
     * 审核加入申请（US-029：通过后入群，拒绝则通知申请人）
     *
     * @param viewer    当前用户（群主/管理员）
     * @param groupId   群组标识
     * @param requestId 申请标识
     * @param approved  是否通过
     * @param reason    拒绝原因（拒绝时必填）
     * @return 群组视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommGroupView handleJoinRequest(String viewer, String groupId, String requestId,
                                           Boolean approved, String reason) {
        String userId = CommGuard.requireUserId(viewer);
        String groupIdValue = CommGuard.requireText(groupId, "群组标识", 64);
        String requestIdValue = CommGuard.requireText(requestId, "申请标识", 64);
        CommGroup group = groupPolicy.requireActive(groupIdValue);
        groupPolicy.requireManager(groupIdValue, userId);
        CommGroupJoinRequest request = joinRequestRepository.findByRequestId(requestIdValue)
                .filter(value -> groupIdValue.equals(value.getGroupId()) && value.pending())
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_GROUP_JOIN_REQUEST_NOT_FOUND,
                        "加入申请不存在或已处理: " + requestIdValue));
        Instant now = Instant.now(commClock);
        if (!Boolean.TRUE.equals(approved)) {
            String rejectReason = CommGuard.requireText(reason, "拒绝原因", 255);
            joinRequestRepository.handle(requestIdValue, GroupJoinRequestStatus.REJECTED,
                    userId, now, userId);
            notificationDispatcher.notify(request.getUserId(), userId, NotificationType.GROUP_JOIN_RESULT,
                    groupIdValue, "你的入群申请被拒绝: " + rejectReason);
            log.info("群加入申请拒绝: groupId={}, requestId={}, operator={}",
                    groupIdValue, requestIdValue, userId);
            return groupAppService.detail(userId, groupIdValue);
        }
        if (group.banned()) {
            throw new CommException(CommErrorCode.COMM_GROUP_BANNED, "群组已封禁，暂不允许加入");
        }
        Optional<CommGroupMember> existing = memberRepository.findByGroupAndUser(
                groupIdValue, request.getUserId());
        if (existing.isPresent() && existing.get().active()) {
            joinRequestRepository.handle(requestIdValue, GroupJoinRequestStatus.APPROVED,
                    userId, now, userId);
            return groupAppService.detail(userId, groupIdValue);
        }
        if (groupRepository.reserveMemberSlot(groupIdValue, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_GROUP_FULL, "群成员已达上限");
        }
        try {
            addOrActivateMember(groupIdValue, request.getUserId(), now);
        } catch (RuntimeException exception) {
            groupRepository.releaseMemberSlot(groupIdValue, 1, userId, now);
            throw exception;
        }
        joinRequestRepository.handle(requestIdValue, GroupJoinRequestStatus.APPROVED,
                userId, now, userId);
        notificationDispatcher.notify(request.getUserId(), userId, NotificationType.GROUP_JOIN_RESULT,
                groupIdValue, "你的入群申请已通过");
        log.info("群加入申请通过: groupId={}, requestId={}, applicant={}, operator={}",
                groupIdValue, requestIdValue, request.getUserId(), userId);
        return groupAppService.detail(userId, groupIdValue);
    }

    private void addOrActivateMember(String groupId, String userId, Instant now) {
        Optional<CommGroupMember> existing = memberRepository.findByGroupAndUser(groupId, userId);
        if (existing.isPresent()) {
            if (memberRepository.activate(existing.get().getMemberId(), userId, now) == 0) {
                throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "成员状态已被修改，请刷新后重试");
            }
            return;
        }
        memberRepository.insert(CommGroupMember.builder()
                .memberId(CommIdGenerator.groupMemberId())
                .groupId(groupId)
                .userId(userId)
                .role(GroupMemberRole.MEMBER)
                .status(GroupMemberStatus.NORMAL)
                .joinedAt(now)
                .createBy(userId)
                .createTime(now)
                .modifyBy(userId)
                .modifyTime(now)
                .build());
    }

    private CommGroupMember requireActiveMember(String groupId, String userId) {
        return memberRepository.findByGroupAndUser(groupId, userId)
                .filter(CommGroupMember::active)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_GROUP_NOT_MEMBER,
                        "目标用户不是群成员: " + userId));
    }

    private void requireOperable(CommGroupMember actor, CommGroupMember target) {
        if (target.getUserId().equals(actor.getUserId())) {
            throw new CommException(CommErrorCode.COMM_SELF_OPERATION_NOT_ALLOWED, "不能对自己执行该操作");
        }
        if (target.getRole() == GroupMemberRole.OWNER) {
            throw new CommException(CommErrorCode.COMM_GROUP_PERMISSION_DENIED, "不能操作群主");
        }
        if (actor.getRole() == GroupMemberRole.ADMIN && target.getRole() == GroupMemberRole.ADMIN) {
            throw new CommException(CommErrorCode.COMM_GROUP_PERMISSION_DENIED, "管理员不能操作其他管理员");
        }
    }
}

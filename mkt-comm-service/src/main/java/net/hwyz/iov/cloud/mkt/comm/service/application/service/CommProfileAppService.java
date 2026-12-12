package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPrivacyCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPrivacyView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommProfileView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFavoriteRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserPrivacyRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommVisibilityPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社区个人主页与隐私设置应用服务（US-011 / US-012）。
 * <p>
 * 主页与收藏可见性按目标用户设置判定；不满足可见性时直接拒绝，不返回部分内容。
 * MKT-COMM-DSN-CR-009：粉丝/关注列表补齐昵称头像（CIAM 单请求一次批量）与关注状态
 * （{@code comm_follow} 单次批量判定，未登录不查库）。
 * MKT-COMM-DSN-CR-010：个人主页出参补齐目标用户昵称/头像（单用户解析，可见性校验通过后才调用 CIAM）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommProfileAppService {

    private final CommPostRepository postRepository;
    private final CommFollowRepository followRepository;
    private final CommBlockRepository blockRepository;
    private final CommFavoriteRepository favoriteRepository;
    private final CommUserPrivacyRepository userPrivacyRepository;
    private final CommPostAppService postAppService;
    private final CommAuthorResolver authorResolver;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 个人主页（US-011）
     *
     * @param viewer 当前用户（可空）
     * @param userId 目标用户
     * @return 主页视图
     */
    public CommProfileView profile(String viewer, String userId) {
        String targetId = CommGuard.requireText(userId, "用户标识", 64);
        boolean self = StringUtils.hasText(viewer) && targetId.equals(viewer);
        CommUserPrivacy privacy = privacyOf(targetId);
        boolean follower = StringUtils.hasText(viewer) && followRepository.exists(viewer, targetId);
        if (!CommVisibilityPolicy.canViewProfile(privacy.getProfileVisibility(), self, follower)) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION, "该用户主页不可见");
        }
        if (!self && StringUtils.hasText(viewer) && blockRepository.existsEither(viewer, targetId)) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，主页不可见");
        }
        long favoriteCount = CommVisibilityPolicy.canViewFavorites(privacy.getFavoriteVisibility(), self)
                ? favoriteRepository.countVisibleByUser(targetId) : 0L;
        // MKT-COMM-DSN-CR-010：目标用户昵称/头像——单用户解析，天然无 N+1；降级/未命中置 null 不中断
        CommUserRef author = authorResolver.resolve(List.of(targetId)).get(targetId);
        return CommViewAssembler.toProfileView(targetId, author,
                postRepository.countByUser(targetId, PostStatus.PUBLISHED),
                followRepository.countFollower(targetId),
                followRepository.countFollowee(targetId),
                favoriteCount,
                privacy, self, follower);
    }

    /**
     * 用户发布帖子（US-011：物理分页）
     *
     * @param viewer 当前用户（可空）
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> posts(String viewer, String userId, Integer page, Integer size) {
        String targetId = requireProfileVisible(viewer, userId);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .userId(targetId)
                .excludeUserIds(excludedUsers(viewer))
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(postAppService.toViews(result.getItems(), viewer,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 用户收藏帖子（US-011 / US-012：按收藏可见性判定）
     *
     * @param viewer 当前用户（可空）
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> favorites(String viewer, String userId, Integer page, Integer size) {
        String targetId = CommGuard.requireText(userId, "用户标识", 64);
        boolean self = StringUtils.hasText(viewer) && targetId.equals(viewer);
        CommUserPrivacy privacy = privacyOf(targetId);
        if (!CommVisibilityPolicy.canViewFavorites(privacy.getFavoriteVisibility(), self)) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION, "该用户收藏不可见");
        }
        if (!self && StringUtils.hasText(viewer) && blockRepository.existsEither(viewer, targetId)) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，收藏不可见");
        }
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .favoritedByUserId(targetId)
                .excludeUserIds(excludedUsers(viewer))
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(postAppService.toViews(result.getItems(), viewer,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 粉丝列表（US-011）
     *
     * @param viewer 当前用户（可空）
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 粉丝分页
     */
    public CommPageView<CommUserRefView> followers(String viewer, String userId, Integer page, Integer size) {
        String targetId = requireProfileVisible(viewer, userId);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        return toUserRefPage(viewer, followRepository.searchFollowerIds(targetId, paging[0], paging[1]));
    }

    /**
     * 关注列表（US-011）
     *
     * @param viewer 当前用户（可空）
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 关注分页
     */
    public CommPageView<CommUserRefView> following(String viewer, String userId, Integer page, Integer size) {
        String targetId = requireProfileVisible(viewer, userId);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        return toUserRefPage(viewer, followRepository.searchFolloweeIds(targetId, paging[0], paging[1]));
    }

    /**
     * 用户标识分页装配为引用视图分页（MKT-COMM-DSN-CR-009）
     * <p>
     * 昵称/头像：对当前页去重后的 {@code userId} 只发起<b>一次</b>批量解析；关注状态：仅当查看者已登录时
     * 对当前页发起<b>一次</b>批量判定（未登录跳过、{@code followed} 恒 {@code false}）。
     *
     * @param viewer 当前用户（可空）
     * @param result 用户标识分页
     * @return 用户引用视图分页
     */
    private CommPageView<CommUserRefView> toUserRefPage(String viewer, CommPage<String> result) {
        List<String> userIds = result.getItems();
        Map<String, CommUserRef> authors = authorResolver.resolve(userIds);
        Set<String> followedUserIds = StringUtils.hasText(viewer) && !userIds.isEmpty()
                ? followRepository.findFollowedUserIds(viewer, userIds) : Set.of();
        return CommPageView.of(userIds.stream()
                        .map(userId -> CommViewAssembler.toUserRefView(userId,
                                authors.get(userId), followedUserIds.contains(userId)))
                        .collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 查询隐私设置（US-012）
     *
     * @param viewer 当前用户
     * @return 隐私设置视图
     */
    public CommPrivacyView privacy(String viewer) {
        String userId = CommGuard.requireUserId(viewer);
        return CommViewAssembler.toPrivacyView(privacyOf(userId));
    }

    /**
     * 更新隐私设置（US-012）
     *
     * @param cmd 隐私设置命令
     * @return 隐私设置视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPrivacyView updatePrivacy(CommPrivacyCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        if (cmd.getProfileVisibility() == null || cmd.getFavoriteVisibility() == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "主页可见性与收藏可见性不能为空");
        }
        Instant now = Instant.now(commClock);
        CommUserPrivacy privacy = CommUserPrivacy.builder()
                .userId(userId)
                .profileVisibility(cmd.getProfileVisibility())
                .favoriteVisibility(cmd.getFavoriteVisibility())
                .createBy(userId)
                .createTime(now)
                .modifyBy(userId)
                .modifyTime(now)
                .build();
        userPrivacyRepository.upsert(privacy);
        log.info("社区隐私设置更新: userId={}, profile={}, favorite={}", userId,
                privacy.getProfileVisibility(), privacy.getFavoriteVisibility());
        return CommViewAssembler.toPrivacyView(privacy);
    }

    private CommUserPrivacy privacyOf(String userId) {
        return userPrivacyRepository.findByUserId(userId)
                .orElseGet(() -> CommUserPrivacy.defaults(userId));
    }

    private String requireProfileVisible(String viewer, String userId) {
        String targetId = CommGuard.requireText(userId, "用户标识", 64);
        boolean self = StringUtils.hasText(viewer) && targetId.equals(viewer);
        CommUserPrivacy privacy = privacyOf(targetId);
        boolean follower = StringUtils.hasText(viewer) && followRepository.exists(viewer, targetId);
        if (!CommVisibilityPolicy.canViewProfile(privacy.getProfileVisibility(), self, follower)) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION, "该用户主页不可见");
        }
        if (!self && StringUtils.hasText(viewer) && blockRepository.existsEither(viewer, targetId)) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，主页不可见");
        }
        return targetId;
    }

    private List<String> excludedUsers(String viewer) {
        if (!StringUtils.hasText(viewer)) {
            return List.of();
        }
        Set<String> excluded = new LinkedHashSet<>();
        excluded.addAll(blockRepository.findBlockedUserIds(viewer));
        excluded.addAll(blockRepository.findBlockerUserIds(viewer));
        return new ArrayList<>(excluded);
    }
}

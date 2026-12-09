package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFavoriteCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFollowCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTargetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommFavoriteView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommFollowView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommLikeView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionAction;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounts;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionRegistry;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFavoriteRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

/**
 * 社区互动应用服务（US-005 / US-006 / US-007 / US-016）。
 * <p>
 * 点赞/关注/收藏依赖关系表唯一约束保证幂等：重复请求返回成功且不重复计数；
 * 拉黑关系在互动前置校验，双向阻断。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommInteractionAppService {

    private final CommPostRepository postRepository;
    private final CommCommentRepository commentRepository;
    private final CommPostStatRepository postStatRepository;
    private final CommLikeRepository likeRepository;
    private final CommFavoriteRepository favoriteRepository;
    private final CommFollowRepository followRepository;
    private final CommBlockRepository blockRepository;
    private final CommBanPolicy banPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final InteractionRegistry interactionRegistry;
    private final Clock commClock;

    /**
     * 点赞（US-005：幂等）
     *
     * @param cmd 点赞命令
     * @return 点赞状态
     */
    @Transactional(rollbackFor = Exception.class)
    public CommLikeView like(CommTargetCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanInteract(userId);
        TargetType targetType = requireTargetType(cmd.getTargetType());
        String targetId = CommGuard.requireText(cmd.getTargetId(), "目标标识", 64);
        String ownerId = validateLikeTarget(targetType, targetId, userId);
        if (ownerId != null && blockRepository.existsEither(userId, ownerId)) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能点赞");
        }
        Instant now = Instant.now(commClock);
        boolean created = likeRepository.insertIgnore(CommIdGenerator.likeId(), userId, targetType,
                targetId, userId, now);
        if (created) {
            increaseLikeCount(targetType, targetId, 1, userId, now);
            if (ownerId != null && notifyOwnerOnLike(targetType)) {
                notificationDispatcher.notify(ownerId, userId, NotificationType.LIKE, targetId, "收到新的点赞");
            }
        }
        return CommLikeView.builder()
                .liked(true)
                .likeCount(currentLikeCount(targetType, targetId))
                .build();
    }

    /**
     * 取消点赞（US-005：幂等）
     *
     * @param viewer     当前用户
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @return 点赞状态
     */
    @Transactional(rollbackFor = Exception.class)
    public CommLikeView unlike(String viewer, TargetType targetType, String targetId) {
        String userId = CommGuard.requireUserId(viewer);
        TargetType type = requireTargetType(targetType);
        String target = CommGuard.requireText(targetId, "目标标识", 64);
        Instant now = Instant.now(commClock);
        if (likeRepository.delete(userId, type, target) > 0) {
            increaseLikeCount(type, target, -1, userId, now);
        }
        return CommLikeView.builder()
                .liked(false)
                .likeCount(currentLikeCount(type, target))
                .build();
    }

    /**
     * 收藏（US-007：幂等）
     *
     * @param cmd 收藏命令
     * @return 收藏状态
     */
    @Transactional(rollbackFor = Exception.class)
    public CommFavoriteView favorite(CommFavoriteCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanInteract(userId);
        String postId = CommGuard.requireText(cmd.getPostId(), "帖子标识", 64);
        CommPost post = requireVisiblePost(postId);
        if (blockRepository.existsEither(userId, post.getUserId())) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能收藏");
        }
        Instant now = Instant.now(commClock);
        postStatRepository.ensure(postId, userId, now);
        if (favoriteRepository.insertIgnore(CommIdGenerator.favoriteId(), userId, postId, userId, now)) {
            postStatRepository.increaseFavorite(postId, 1, userId, now);
        }
        return CommFavoriteView.builder()
                .favorited(true)
                .favoriteCount(favoriteCount(postId))
                .build();
    }

    /**
     * 取消收藏（US-007：幂等）
     *
     * @param viewer 当前用户
     * @param postId 帖子标识
     * @return 收藏状态
     */
    @Transactional(rollbackFor = Exception.class)
    public CommFavoriteView unfavorite(String viewer, String postId) {
        String userId = CommGuard.requireUserId(viewer);
        String postIdValue = CommGuard.requireText(postId, "帖子标识", 64);
        Instant now = Instant.now(commClock);
        if (favoriteRepository.delete(userId, postIdValue) > 0) {
            postStatRepository.increaseFavorite(postIdValue, -1, userId, now);
        }
        return CommFavoriteView.builder()
                .favorited(false)
                .favoriteCount(favoriteCount(postIdValue))
                .build();
    }

    /**
     * 关注（US-006：单向、幂等）
     *
     * @param cmd 关注命令
     * @return 关注状态
     */
    @Transactional(rollbackFor = Exception.class)
    public CommFollowView follow(CommFollowCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanInteract(userId);
        String followeeId = CommGuard.requireText(cmd.getTargetUserId(), "被关注人", 64);
        if (followeeId.equals(userId)) {
            throw new CommException(CommErrorCode.COMM_SELF_OPERATION_NOT_ALLOWED, "不能关注自己");
        }
        if (blockRepository.existsEither(userId, followeeId)) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能关注");
        }
        Instant now = Instant.now(commClock);
        if (followRepository.insertIgnore(CommIdGenerator.followId(), userId, followeeId, userId, now)) {
            notificationDispatcher.notify(followeeId, userId, NotificationType.FOLLOW, userId, "有新的粉丝关注");
        }
        return CommFollowView.builder()
                .followed(true)
                .followerCount(followRepository.countFollower(followeeId))
                .build();
    }

    /**
     * 取消关注（US-006：幂等）
     *
     * @param viewer     当前用户
     * @param followeeId 被关注人
     * @return 关注状态
     */
    @Transactional(rollbackFor = Exception.class)
    public CommFollowView unfollow(String viewer, String followeeId) {
        String userId = CommGuard.requireUserId(viewer);
        String followeeIdValue = CommGuard.requireText(followeeId, "被关注人", 64);
        followRepository.delete(userId, followeeIdValue);
        return CommFollowView.builder()
                .followed(false)
                .followerCount(followRepository.countFollower(followeeIdValue))
                .build();
    }

    /**
     * 拉黑（US-016：幂等）
     *
     * @param cmd 拉黑命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void block(CommFollowCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanInteract(userId);
        String blockedUserId = CommGuard.requireText(cmd.getTargetUserId(), "被拉黑人", 64);
        if (blockedUserId.equals(userId)) {
            throw new CommException(CommErrorCode.COMM_SELF_OPERATION_NOT_ALLOWED, "不能拉黑自己");
        }
        Instant now = Instant.now(commClock);
        blockRepository.insertIgnore(CommIdGenerator.blockId(), userId, blockedUserId, userId, now);
        log.info("社区拉黑: userId={}, blockedUserId={}", userId, blockedUserId);
    }

    /**
     * 解除拉黑（US-016：幂等）
     *
     * @param viewer        当前用户
     * @param blockedUserId 被拉黑人
     */
    @Transactional(rollbackFor = Exception.class)
    public void unblock(String viewer, String blockedUserId) {
        String userId = CommGuard.requireUserId(viewer);
        blockRepository.delete(userId, CommGuard.requireText(blockedUserId, "被拉黑人", 64));
    }

    private TargetType requireTargetType(TargetType targetType) {
        if (targetType == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "目标类型不能为空");
        }
        return targetType;
    }

    /**
     * 点赞目标写前校验并解析归属人（按目标类型分派；取消点赞不做目标校验，允许清理历史点赞）
     *
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @param userId     当前用户
     * @return 归属人（无作者目标返回 null）
     */
    private String validateLikeTarget(TargetType targetType, String targetId, String userId) {
        if (targetType == TargetType.COMMENT) {
            CommComment comment = commentRepository.findByCommentId(targetId)
                    .orElseThrow(() -> new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND,
                            "评论不存在: " + targetId));
            if (!comment.getStatus().visible()) {
                throw new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND, "评论不可见: " + targetId);
            }
            // 评论所属目标的可读性：帖子校验可见性，活动读路径不调用 mkt-cms（MKT-COMM-DSN-CR-007）
            interactionRegistry.target(bizTypeOf(comment)).requireReadable(comment.getBizId());
            return comment.getUserId();
        }
        BizType bizType = BizType.fromTargetType(targetType);
        InteractionTarget target = interactionRegistry.target(bizType)
                .validate(targetId, userId, InteractionAction.LIKE);
        if (!target.isLikeable()) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE,
                    "互动目标未开启点赞: " + targetId);
        }
        return target.getOwnerId();
    }

    private boolean notifyOwnerOnLike(TargetType targetType) {
        if (targetType == TargetType.COMMENT) {
            return true;
        }
        return interactionRegistry.notificationPolicy(BizType.fromTargetType(targetType))
                .notifyOwnerOnLike();
    }

    private BizType bizTypeOf(CommComment comment) {
        return comment.getBizType() == null ? BizType.POST : comment.getBizType();
    }

    private CommPost requireVisiblePost(String postId) {
        CommPost post = postRepository.findByPostId(postId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                        "帖子不存在: " + postId));
        if (!post.getStatus().visible()) {
            throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "帖子不可见: " + postId);
        }
        return post;
    }

    private void increaseLikeCount(TargetType targetType, String targetId, int delta,
                                   String operator, Instant now) {
        if (targetType == TargetType.COMMENT) {
            commentRepository.increaseLikeCount(targetId, delta);
            return;
        }
        interactionRegistry.counter(BizType.fromTargetType(targetType))
                .increaseLike(targetId, delta, operator, now);
    }

    private long currentLikeCount(TargetType targetType, String targetId) {
        if (targetType == TargetType.COMMENT) {
            return commentRepository.findByCommentId(targetId)
                    .map(comment -> comment.getLikeCount() == null ? 0L : comment.getLikeCount())
                    .orElse(0L);
        }
        InteractionCounts counts = interactionRegistry.counter(BizType.fromTargetType(targetType))
                .counts(java.util.List.of(targetId)).get(targetId);
        return counts == null ? 0L : counts.getLikeCount();
    }

    private long favoriteCount(String postId) {
        CommPostStat stat = postStatRepository.findByPostIds(java.util.List.of(postId)).get(postId);
        return stat == null || stat.getFavoriteCount() == null ? 0L : stat.getFavoriteCount();
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommCommentQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommMentionParser;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社区评论应用服务（US-004 / US-020 / US-022）。
 * <p>
 * 一级评论 rootId = 0；楼中楼记录 rootId 与 parentId；
 * 命中拦截级敏感词拒绝，命中转人工级进入待审核；评论默认后审（VISIBLE）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommCommentAppService {

    private final CommCommentRepository commentRepository;
    private final CommPostRepository postRepository;
    private final CommPostStatRepository postStatRepository;
    private final CommLikeRepository likeRepository;
    private final CommBlockRepository blockRepository;
    private final CommSensitiveWordFilter sensitiveWordFilter;
    private final CommBanPolicy banPolicy;
    private final CommGroupPolicy groupPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final CommAuthorResolver authorResolver;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 评论 / 楼中楼回复（US-004）
     *
     * @param cmd 评论命令
     * @return 评论视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommCommentView create(CommCommentCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanPublish(userId);
        String postId = CommGuard.requireText(cmd.getPostId(), "帖子标识", 64);
        CommPost post = requireVisiblePost(postId);
        if (post.inGroup()) {
            // 群内帖子评论：要求群成员且未被群禁言（MKT-COMM-DSN-CR-002 US-031）
            groupPolicy.requireCanPublishInGroup(post.getGroupId(), userId);
        }
        if (blockRepository.existsEither(userId, post.getUserId())) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能评论");
        }
        String content = cmd.getContent() == null ? "" : cmd.getContent().trim();
        if (content.isEmpty()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_EMPTY, "评论内容不能为空");
        }
        if (content.length() > properties.getCommentMaxLength()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_TOO_LONG,
                    "评论不得超过 " + properties.getCommentMaxLength() + " 字");
        }
        String rootId = "0";
        String parentId = "0";
        String replyToUserId = "";
        String notifyUserId = post.getUserId();
        NotificationType notifyType = NotificationType.COMMENT;
        String notifyContent = "你的帖子收到新评论";
        if (StringUtils.hasText(cmd.getParentId())) {
            CommComment parent = commentRepository.findByCommentId(
                            CommGuard.requireText(cmd.getParentId(), "父评论标识", 64))
                    .orElseThrow(() -> new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND,
                            "父评论不存在: " + cmd.getParentId()));
            if (!postId.equals(parent.getPostId()) || !parent.getStatus().visible()) {
                throw new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND, "父评论不可回复");
            }
            if (blockRepository.existsEither(userId, parent.getUserId())) {
                throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能回复");
            }
            rootId = parent.rootComment() ? parent.getCommentId() : parent.getRootId();
            parentId = parent.getCommentId();
            replyToUserId = parent.getUserId();
            notifyUserId = parent.getUserId();
            notifyType = NotificationType.REPLY;
            notifyContent = "你的评论收到新回复";
        }
        SensitiveLevel hit = sensitiveWordFilter.match(content);
        if (hit == SensitiveLevel.BLOCK) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_HIT, "评论命中拦截级敏感词");
        }
        Instant now = Instant.now(commClock);
        CommComment comment = CommComment.builder()
                .commentId(CommIdGenerator.commentId())
                .postId(postId)
                .userId(userId)
                .content(content)
                .rootId(rootId)
                .parentId(parentId)
                .replyToUserId(replyToUserId)
                .likeCount(0L)
                .status(hit == SensitiveLevel.MANUAL ? CommentStatus.PENDING : CommentStatus.VISIBLE)
                .sensitiveHit(hit == SensitiveLevel.MANUAL)
                .createBy(userId)
                .createTime(now)
                .modifyBy(userId)
                .modifyTime(now)
                .build();
        commentRepository.insert(comment);
        if (comment.getStatus().visible()) {
            postStatRepository.increaseComment(postId, 1, userId, now);
            notificationDispatcher.notify(notifyUserId, userId, notifyType, postId, notifyContent);
            notificationDispatcher.notifyAll(CommMentionParser.parse(content), userId,
                    NotificationType.MENTION, comment.getCommentId(), "评论中提到了你");
        }
        log.info("社区评论创建: commentId={}, postId={}, userId={}, status={}",
                comment.getCommentId(), postId, userId, comment.getStatus());
        return CommViewAssembler.toCommentView(comment, false, 0L, resolveAuthor(userId));
    }

    /**
     * 作者删除评论（US-004）
     *
     * @param viewer    当前用户
     * @param commentId 评论标识
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String viewer, String commentId) {
        String userId = CommGuard.requireUserId(viewer);
        CommComment comment = requireComment(CommGuard.requireText(commentId, "评论标识", 64));
        if (!comment.getUserId().equals(userId)) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION, "只能删除自己的评论");
        }
        if (!CommComment.deletable(comment.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "评论已删除");
        }
        Instant now = Instant.now(commClock);
        if (commentRepository.updateStatus(comment.getCommentId(), comment.getStatus(),
                CommentStatus.DELETED, userId, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "评论状态已被修改，请刷新后重试");
        }
        if (comment.getStatus().visible()) {
            postStatRepository.increaseComment(comment.getPostId(), -1, userId, now);
        }
        log.info("社区评论删除: commentId={}, userId={}", comment.getCommentId(), userId);
    }

    /**
     * 楼中楼回复列表（物理分页）
     *
     * @param viewer  当前用户（可空）
     * @param rootId  根评论标识
     * @param page    页码
     * @param size    页大小
     * @return 回复分页
     */
    public CommPageView<CommCommentView> replies(String viewer, String rootId, Integer page, Integer size) {
        CommComment root = requireComment(CommGuard.requireText(rootId, "根评论标识", 64));
        if (!root.getStatus().visible()) {
            throw new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND, "评论不可见: " + rootId);
        }
        requireVisiblePost(root.getPostId());
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommComment> result = commentRepository.search(CommCommentQuery.builder()
                .postId(root.getPostId())
                .rootId(root.getCommentId())
                .status(CommentStatus.VISIBLE)
                .page(paging[0])
                .size(paging[1])
                .build());
        return toPageView(result, viewer);
    }

    /**
     * 评论审核列表（US-020：物理分页）
     *
     * @param status 状态（可空）
     * @param keyword 关键词（可空）
     * @param page   页码
     * @param size   页大小
     * @return 评论分页
     */
    public CommPageView<CommCommentView> reviewList(CommentStatus status, String keyword,
                                                    Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommComment> result = commentRepository.search(CommCommentQuery.builder()
                .status(status)
                .keyword(CommGuard.optionalText(keyword, "关键词", 64))
                .page(paging[0])
                .size(paging[1])
                .build());
        return toPageView(result, null);
    }

    /**
     * 审核评论（US-020）
     *
     * @param cmd 审核命令
     * @return 评论视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommCommentView review(CommReviewCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String commentId = CommGuard.requireText(cmd.getTargetId(), "评论标识", 64);
        boolean approved = Boolean.TRUE.equals(cmd.getApproved());
        CommComment comment = requireComment(commentId);
        if (!CommComment.reviewable(comment.getStatus())) {
            throw new CommException(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED, "该评论已审核处理");
        }
        Instant now = Instant.now(commClock);
        CommentStatus target = approved ? CommentStatus.VISIBLE : CommentStatus.HIDDEN;
        if (commentRepository.updateStatus(commentId, CommentStatus.PENDING, target, operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED, "该评论已审核处理");
        }
        if (approved) {
            postStatRepository.increaseComment(comment.getPostId(), 1, operator, now);
        }
        log.info("社区评论审核完成: commentId={}, approved={}, operator={}", commentId, approved, operator);
        return CommViewAssembler.toCommentView(comment.toBuilder()
                .status(target).modifyBy(operator).modifyTime(now).build(), false, 0L,
                resolveAuthor(comment.getUserId()));
    }

    /**
     * 下架评论（US-022）
     *
     * @param commentId 评论标识
     * @param operator  操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void offline(String commentId, String operator) {
        String commentIdValue = CommGuard.requireText(commentId, "评论标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommComment comment = requireComment(commentIdValue);
        if (!CommComment.offlinable(comment.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "仅展示中评论可下架");
        }
        Instant now = Instant.now(commClock);
        if (commentRepository.offline(commentIdValue, CommentStatus.VISIBLE, operatorValue, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "评论状态已被修改，请刷新后重试");
        }
        postStatRepository.increaseComment(comment.getPostId(), -1, operatorValue, now);
        log.info("社区评论下架: commentId={}, operator={}", commentIdValue, operatorValue);
    }

    /**
     * 恢复评论（US-022）
     *
     * @param commentId 评论标识
     * @param operator  操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void restore(String commentId, String operator) {
        String commentIdValue = CommGuard.requireText(commentId, "评论标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommComment comment = requireComment(commentIdValue);
        if (!CommComment.restorable(comment.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "仅已下架评论可恢复");
        }
        CommentStatus restored = comment.getPreOfflineStatus() == null
                ? CommentStatus.VISIBLE : comment.getPreOfflineStatus();
        Instant now = Instant.now(commClock);
        if (commentRepository.restore(commentIdValue, restored, operatorValue, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "评论状态已被修改，请刷新后重试");
        }
        if (restored.visible()) {
            postStatRepository.increaseComment(comment.getPostId(), 1, operatorValue, now);
        }
        log.info("社区评论恢复: commentId={}, operator={}", commentIdValue, operatorValue);
    }

    /**
     * 强制删除评论（US-022）
     *
     * @param commentId 评论标识
     * @param operator  操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void forceDelete(String commentId, String operator) {
        String commentIdValue = CommGuard.requireText(commentId, "评论标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommComment comment = requireComment(commentIdValue);
        if (!CommComment.deletable(comment.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "评论已删除");
        }
        Instant now = Instant.now(commClock);
        if (commentRepository.updateStatus(commentIdValue, comment.getStatus(),
                CommentStatus.DELETED, operatorValue, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "评论状态已被修改，请刷新后重试");
        }
        if (comment.getStatus().visible()) {
            postStatRepository.increaseComment(comment.getPostId(), -1, operatorValue, now);
        }
        log.info("社区评论强制删除: commentId={}, operator={}", commentIdValue, operatorValue);
    }

    /**
     * 按标识取可见评论（供举报处理/互动复用）
     *
     * @param commentId 评论标识
     * @return 评论
     */
    public CommComment requireComment(String commentId) {
        return commentRepository.findByCommentId(commentId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND,
                        "评论不存在: " + commentId));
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

    private CommPageView<CommCommentView> toPageView(CommPage<CommComment> page, String viewer) {
        List<String> commentIds = page.getItems().stream()
                .map(CommComment::getCommentId).collect(Collectors.toList());
        Set<String> liked = StringUtils.hasText(viewer)
                ? likeRepository.findLikedTargetIds(viewer, TargetType.COMMENT, commentIds) : Set.of();
        // MKT-COMM-DSN-CR-005 §17.2：本页评论作者去重后一次批量解析
        Map<String, CommUserRef> authors = authorResolver.resolve(page.getItems().stream()
                .map(CommComment::getUserId).collect(Collectors.toList()));
        return CommPageView.of(page.getItems().stream()
                        .map(comment -> CommViewAssembler.toCommentView(comment,
                                liked.contains(comment.getCommentId()), 0L,
                                authors.get(comment.getUserId())))
                        .collect(Collectors.toList()),
                page.getTotal(), page.getPage(), page.getSize(), view -> view);
    }

    /**
     * 单条评论作者解析（写操作返回体，单次调用）
     */
    private CommUserRef resolveAuthor(String userId) {
        return authorResolver.resolve(List.of(userId)).get(userId);
    }
}

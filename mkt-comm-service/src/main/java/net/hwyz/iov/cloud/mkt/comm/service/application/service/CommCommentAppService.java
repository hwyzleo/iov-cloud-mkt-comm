package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentBatchReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionAction;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounter;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionNotificationPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionRegistry;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommCommentQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommMentionParser;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社区评论应用服务（US-004 / US-020 / US-022）。
 * <p>
 * MKT-COMM-DSN-CR-007：互动目标统一为 {@code bizType + bizId} 并经 {@link InteractionRegistry} 分派——
 * 目标校验走领域端口（帖子/活动各自实现），计数、审核口径、通知策略按 {@code bizType} 注册，
 * <b>不再出现 {@code if (POST) else} 二元分支</b>。
 * <p>
 * 帖子评论口径零变化（后审、计数写 comm_post_stat、通知作者）；活动评论先审后发、计数写
 * comm_interaction_stat、无作者不通知。一级评论 rootId = 0；楼中楼记录 rootId 与 parentId。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommCommentAppService {

    private final CommCommentRepository commentRepository;
    private final CommLikeRepository likeRepository;
    private final CommBlockRepository blockRepository;
    private final CommSensitiveWordFilter sensitiveWordFilter;
    private final CommBanPolicy banPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final CommAuthorResolver authorResolver;
    private final InteractionRegistry interactionRegistry;
    private final CommProperties properties;
    private final PlatformTransactionManager transactionManager;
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
        BizType bizType = resolveBizType(cmd.getBizType(), cmd.getPostId(), cmd.getBizId());
        String bizId = resolveBizId(bizType, cmd.getPostId(), cmd.getBizId());
        InteractionTarget target = interactionRegistry.target(bizType)
                .validate(bizId, userId, InteractionAction.COMMENT);
        if (!target.isCommentable()) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE,
                    "互动目标未开启评论: " + bizId);
        }
        if (target.ownerPresent() && blockRepository.existsEither(userId, target.getOwnerId())) {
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
        if (StringUtils.hasText(cmd.getParentId())) {
            CommComment parent = requireComment(
                    CommGuard.requireText(cmd.getParentId(), "父评论标识", 64));
            CommComment parentTarget = parent.normalizeTarget();
            BizType parentBizType = parentTarget.getBizType();
            if (parentBizType != bizType || !bizId.equals(parentTarget.getBizId())
                    || !parent.getStatus().visible()) {
                throw new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND, "父评论不可回复");
            }
            if (blockRepository.existsEither(userId, parent.getUserId())) {
                throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能回复");
            }
            rootId = parent.rootComment() ? parent.getCommentId() : parent.getRootId();
            parentId = parent.getCommentId();
            replyToUserId = parent.getUserId();
        }
        SensitiveLevel hit = sensitiveWordFilter.match(content);
        if (hit == SensitiveLevel.BLOCK) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_HIT, "评论命中拦截级敏感词");
        }
        CommentStatus status = interactionRegistry.reviewPolicy(bizType).decide(hit);
        Instant now = Instant.now(commClock);
        CommComment comment = CommComment.builder()
                .commentId(CommIdGenerator.commentId())
                .bizType(bizType)
                .bizId(bizId)
                .postId(bizType == BizType.POST ? bizId : null)
                .userId(userId)
                .content(content)
                .rootId(rootId)
                .parentId(parentId)
                .replyToUserId(replyToUserId)
                .likeCount(0L)
                .status(status)
                .sensitiveHit(hit == SensitiveLevel.MANUAL)
                .createBy(userId)
                .createTime(now)
                .modifyBy(userId)
                .modifyTime(now)
                .build();
        commentRepository.insert(comment);
        if (status.visible()) {
            interactionRegistry.counter(bizType).increaseComment(bizId, 1, userId, now);
            dispatchNotifications(comment, target, false);
        }
        log.info("社区评论创建: commentId={}, bizType={}, bizId={}, userId={}, status={}",
                comment.getCommentId(), bizType, bizId, userId, status);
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
            increaseCommentCount(comment, -1, userId, now);
        }
        log.info("社区评论删除: commentId={}, userId={}", comment.getCommentId(), userId);
    }

    /**
     * 按互动目标查询一级评论（物理分页，MKT-COMM-DSN-CR-007 §19.5.2）
     * <p>
     * 读路径不调用 mkt-cms：活动下线后历史评论仍可读（INV-3）。
     * 可见性：所有人只看 VISIBLE；本人额外可见自己的 PENDING（带「审核中」标记由客户端按 status 渲染）。
     *
     * @param viewer 当前用户（可空）
     * @param bizType 目标类型（缺省 POST）
     * @param bizId   目标标识
     * @param page    页码（从 0 开始）
     * @param size    页大小
     * @return 评论分页
     */
    public CommPageView<CommCommentView> listByTarget(String viewer, BizType bizType, String bizId,
                                                      Integer page, Integer size) {
        BizType type = bizType == null ? BizType.POST : bizType;
        String targetId = CommGuard.requireText(bizId, "目标标识", 64);
        interactionRegistry.target(type).requireReadable(targetId);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommComment> result = commentRepository.search(CommCommentQuery.builder()
                .bizType(type)
                .bizId(targetId)
                .rootId("0")
                .includePendingForUser(StringUtils.hasText(viewer) ? viewer : null)
                .page(paging[0])
                .size(paging[1])
                .build());
        return toPageView(result, viewer);
    }

    /**
     * 楼中楼回复列表（物理分页）
     *
     * @param viewer 当前用户（可空）
     * @param rootId 根评论标识
     * @param page   页码
     * @param size   页大小
     * @return 回复分页
     */
    public CommPageView<CommCommentView> replies(String viewer, String rootId, Integer page, Integer size) {
        CommComment root = requireComment(CommGuard.requireText(rootId, "根评论标识", 64));
        if (!root.getStatus().visible()) {
            throw new CommException(CommErrorCode.COMM_COMMENT_NOT_FOUND, "评论不可见: " + rootId);
        }
        CommComment rootTarget = root.normalizeTarget();
        interactionRegistry.target(rootTarget.getBizType()).requireReadable(rootTarget.getBizId());
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        // 与一级评论列表口径一致：公开只读 VISIBLE，本人额外可见自己的 PENDING（活动先审后发场景）
        CommPage<CommComment> result = commentRepository.search(CommCommentQuery.builder()
                .bizType(rootTarget.getBizType())
                .bizId(rootTarget.getBizId())
                .rootId(root.getCommentId())
                .includePendingForUser(StringUtils.hasText(viewer) ? viewer : null)
                .page(paging[0])
                .size(paging[1])
                .build());
        return toPageView(result, viewer);
    }

    /**
     * 评论审核列表（US-020：物理分页）
     *
     * @param status  状态（可空）
     * @param bizType 来源目标类型（可空，MKT-COMM-DSN-CR-007）
     * @param bizId   来源目标标识（可空）
     * @param keyword 关键词（可空）
     * @param page    页码
     * @param size    页大小
     * @return 评论分页
     */
    public CommPageView<CommCommentView> reviewList(CommentStatus status, BizType bizType, String bizId,
                                                    String keyword, Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommComment> result = commentRepository.search(CommCommentQuery.builder()
                .bizType(bizType)
                .bizId(CommGuard.optionalText(bizId, "目标标识", 64))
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
        return doReview(operator, commentId, Boolean.TRUE.equals(cmd.getApproved()));
    }

    /**
     * 单条审核事务内逻辑（供单条端点与批量审核复用）
     * <p>
     * 必须是私有方法：单条端点经 Spring 代理进入 {@link #review(CommReviewCmd)} 开启事务；
     * 批量审核由 {@link #reviewBatch} 用 REQUIRES_NEW 的 {@link TransactionTemplate} 包裹本方法，
     * 保证「单条原子 + 逐条独立」，避免自调用绕过代理导致状态与计数不在同一事务。
     *
     * @param operator  操作人
     * @param commentId 评论标识
     * @param approved  是否通过
     * @return 审核后的评论视图
     */
    private CommCommentView doReview(String operator, String commentId, boolean approved) {
        CommComment comment = requireComment(commentId);
        if (!CommComment.reviewable(comment.getStatus())) {
            throw new CommException(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED, "该评论已审核处理");
        }
        Instant now = Instant.now(commClock);
        CommentStatus target = approved ? CommentStatus.VISIBLE : CommentStatus.HIDDEN;
        if (commentRepository.updateStatus(commentId, CommentStatus.PENDING, target, operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED, "该评论已审核处理");
        }
        BizType bizType = bizTypeOf(comment);
        if (approved) {
            increaseCommentCount(comment, 1, operator, now);
            // 待审评论创建时未发通知，通过审核时补发（REPLY / MENTION / 有作者目标的 COMMENT）
            dispatchNotifications(comment, null, true);
        }
        log.info("社区评论审核完成: commentId={}, bizType={}, approved={}, operator={}",
                commentId, bizType, approved, operator);
        return CommViewAssembler.toCommentView(comment.toBuilder()
                .status(target).modifyBy(operator).modifyTime(now).build(), false, 0L,
                resolveAuthor(comment.getUserId()));
    }

    /**
     * 批量审核评论（MKT-COMM-DSN-CR-007 §19.5.3）
     * <p>
     * 逐条独立处理：单条失败（已处理/不存在）计入失败明细并继续，不允许一条失败导致整批回滚。
     *
     * @param cmd 批量审核命令
     * @return 批量结果
     */
    public CommBatchReviewView reviewBatch(CommCommentBatchReviewCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        List<String> commentIds = cmd.getCommentIds();
        if (commentIds == null || commentIds.isEmpty()) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "评论标识不能为空");
        }
        int limit = properties.getInteraction().getCommentBatchReviewLimit();
        if (commentIds.size() > limit) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "批量审核单次不得超过 " + limit + " 条");
        }
        boolean approved = Boolean.TRUE.equals(cmd.getApproved());
        TransactionTemplate itemTransaction = new TransactionTemplate(transactionManager);
        itemTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        int success = 0;
        List<String> failures = new ArrayList<>();
        for (String commentId : commentIds) {
            try {
                // 逐条独立事务：本条状态 + 计数 + 通知要么全部生效，要么全部回滚，不影响其它条目
                itemTransaction.executeWithoutResult(status -> doReview(operator, commentId, approved));
                success++;
            } catch (CommException exception) {
                failures.add(commentId);
                log.warn("评论批量审核单条失败: commentId={}, code={}",
                        commentId, exception.getErrorCode().getCode());
            }
        }
        log.info("社区评论批量审核: total={}, success={}, failed={}, operator={}",
                commentIds.size(), success, failures.size(), operator);
        return CommBatchReviewView.builder()
                .success(success)
                .failed(failures.size())
                .failures(failures)
                .build();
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
        increaseCommentCount(comment, -1, operatorValue, now);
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
            increaseCommentCount(comment, 1, operatorValue, now);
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
            increaseCommentCount(comment, -1, operatorValue, now);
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

    private BizType resolveBizType(BizType bizType, String postId, String bizId) {
        boolean hasPost = StringUtils.hasText(postId);
        boolean hasBiz = StringUtils.hasText(bizId);
        if (hasPost && hasBiz && !postId.trim().equals(bizId.trim())) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "postId 与 bizId 不一致，请只传其一");
        }
        if (bizType != null) {
            return bizType;
        }
        return BizType.POST;
    }

    private String resolveBizId(BizType bizType, String postId, String bizId) {
        String value = StringUtils.hasText(bizId) ? bizId : postId;
        return CommGuard.requireText(value, "互动目标标识", 64);
    }

    private BizType bizTypeOf(CommComment comment) {
        return comment.getBizType() == null ? BizType.POST : comment.getBizType();
    }

    private InteractionCounter counterOf(CommComment comment) {
        return interactionRegistry.counter(bizTypeOf(comment));
    }

    /**
     * 评论计数回写（按 {@code bizType} 分派；兼容仅设置 postId 的历史对象）
     *
     * @param comment  评论
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     */
    private void increaseCommentCount(CommComment comment, int delta, String operator, Instant now) {
        CommComment target = comment.normalizeTarget();
        interactionRegistry.counter(target.getBizType())
                .increaseComment(target.getBizId(), delta, operator, now);
    }

    /**
     * 互动通知派发（按 bizType 分派；无作者目标仅 REPLY / MENTION）
     *
     * @param comment   评论
     * @param target    目标快照（审核通过路径为空，此时仅发 REPLY / MENTION）
     * @param onApprove 是否审核通过补发
     */
    private void dispatchNotifications(CommComment comment, InteractionTarget target, boolean onApprove) {
        BizType bizType = bizTypeOf(comment);
        InteractionNotificationPolicy policy = interactionRegistry.notificationPolicy(bizType);
        String ownerId = target == null ? null : target.getOwnerId();
        String bizId = comment.normalizeTarget().getBizId();
        // 楼中楼回复只通知被回复人，不重复通知内容作者（与既有口径一致）
        if (!onApprove && ownerId != null && !StringUtils.hasText(comment.getReplyToUserId())
                && policy.notifyOwnerOnComment()) {
            notificationDispatcher.notify(ownerId, comment.getUserId(), NotificationType.COMMENT,
                    bizId, "你的帖子收到新评论");
        }
        if (StringUtils.hasText(comment.getReplyToUserId())) {
            notificationDispatcher.notify(comment.getReplyToUserId(), comment.getUserId(),
                    NotificationType.REPLY, bizId, "你的评论收到新回复");
        }
        notificationDispatcher.notifyAll(CommMentionParser.parse(comment.getContent()), comment.getUserId(),
                NotificationType.MENTION, comment.getCommentId(), "评论中提到了你");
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

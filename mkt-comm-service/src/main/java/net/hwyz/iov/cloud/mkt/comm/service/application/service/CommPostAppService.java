package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommOperatorPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommCommentQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostImage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFavoriteRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostImageRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommMentionParser;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommTopicNameParser;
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
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社区帖子应用服务（US-001 / US-002 / US-003 / US-008 / US-019 / US-022）。
 * <p>
 * 发帖走先审后发；敏感词命中拦截级直接拒绝，命中转人工级进入待审核并标记；
 * 编辑后重新进入待审核；下架记录下架前状态以支持恢复；列表查询全部物理分页。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommPostAppService {

    private final CommPostRepository postRepository;
    private final CommPostImageRepository postImageRepository;
    private final CommPostTopicRepository postTopicRepository;
    private final CommTopicRepository topicRepository;
    private final CommPostStatRepository postStatRepository;
    private final CommCommentRepository commentRepository;
    private final CommLikeRepository likeRepository;
    private final CommFavoriteRepository favoriteRepository;
    private final CommFollowRepository followRepository;
    private final CommBlockRepository blockRepository;
    private final CommSensitiveWordFilter sensitiveWordFilter;
    private final CommBanPolicy banPolicy;
    private final CommGroupPolicy groupPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final CommAuthorResolver authorResolver;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 发帖（US-001）
     *
     * @param cmd 发帖命令
     * @return 帖子视图（作者视角，含待审核状态）
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPostView create(CommPostCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanPublish(userId);
        String content = normalizeContent(cmd.getContent());
        List<String> images = normalizeImages(cmd.getImages());
        String repostOf = StringUtils.hasText(cmd.getRepostOfPostId()) ? cmd.getRepostOfPostId().trim() : "";
        String groupId = StringUtils.hasText(cmd.getGroupId())
                ? CommGuard.requireText(cmd.getGroupId(), "群组标识", 64) : "";
        if (!groupId.isEmpty()) {
            // 群内发帖：正常群 + 在群成员 + 未被群禁言（MKT-COMM-DSN-CR-002 US-031）
            groupPolicy.requireCanPublishInGroup(groupId, userId);
        }
        if (content.isEmpty() && images.isEmpty() && repostOf.isEmpty()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_EMPTY, "正文与图片不能同时为空");
        }
        if (content.length() > properties.getPostMaxLength()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_TOO_LONG,
                    "帖子正文不得超过 " + properties.getPostMaxLength() + " 字");
        }
        if (!repostOf.isEmpty()) {
            CommPost original = postRepository.findByPostId(repostOf)
                    .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "原帖不存在: " + repostOf));
            if (!original.getStatus().visible()) {
                throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "原帖不可见: " + repostOf);
            }
        }
        SensitiveLevel hit = sensitiveWordFilter.match(content);
        if (hit == SensitiveLevel.BLOCK) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_HIT, "内容命中拦截级敏感词");
        }
        Instant now = Instant.now(commClock);
        CommPost post = CommPost.builder()
                .postId(CommIdGenerator.postId())
                .userId(userId)
                .content(content)
                .repostOfPostId(repostOf)
                .groupId(groupId)
                .groupPinned(false)
                .status(PostStatus.PENDING_REVIEW)
                .source(PostSource.USER)
                .sensitiveHit(hit == SensitiveLevel.MANUAL)
                .createBy(userId)
                .createTime(now)
                .modifyBy(userId)
                .modifyTime(now)
                .build();
        postRepository.insert(post);
        saveImages(post.getPostId(), images, userId, now);
        linkTopics(post.getPostId(), content, userId, now);
        postStatRepository.ensure(post.getPostId(), userId, now);
        log.info("社区发帖提交待审核: postId={}, userId={}, sensitiveHit={}",
                post.getPostId(), userId, hit != null);
        return detailView(userId, post.getPostId(), Integer.MAX_VALUE).getPost();
    }

    /**
     * 运营后台发帖（US-037：免审直发 + 审计留痕）
     * <p>
     * 与 {@link #create} 的关键差异（MKT-COMM-DSN-CR-006 §18.6）：
     * <ul>
     *   <li>作者（{@code authorUserId}）与操作人（{@code operator}）分离；</li>
     *   <li>作者必须为真实 CIAM 账号，未命中/降级一律拒绝（104029，fail-closed）；</li>
     *   <li>免审直发 {@code PUBLISHED} 且来源标记 {@code OPERATOR}，审核字段记操作人；</li>
     *   <li>账号处置策略<b>不豁免</b>（作者禁言/封禁生效中 → 104008）；</li>
     *   <li>挂群组发帖免成员/群禁言校验，但群不存在/已解散（104019）与群封禁（104024）仍拒绝。</li>
     * </ul>
     *
     * @param cmd 运营发帖命令
     * @return 帖子视图（后台视角，含来源与全部图片）
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPostView createByOperator(CommOperatorPostCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String authorUserId = CommGuard.requireText(cmd.getAuthorUserId(), "作者账号", 64);
        // 作者存在性（fail-closed）：未命中与 CIAM 降级同样拒绝，避免发到不存在的账号
        Map<String, CommUserRef> authors = authorResolver.resolve(List.of(authorUserId));
        if (!authors.containsKey(authorUserId)) {
            throw new CommException(CommErrorCode.COMM_AUTHOR_NOT_FOUND,
                    "作者账号不存在或账号服务不可用: " + authorUserId);
        }
        // 账号处置策略不豁免（US-037）
        banPolicy.requireCanPublish(authorUserId);
        String content = normalizeContent(cmd.getContent());
        List<String> images = normalizeImages(cmd.getImages());
        String repostOf = StringUtils.hasText(cmd.getRepostOfPostId()) ? cmd.getRepostOfPostId().trim() : "";
        String groupId = StringUtils.hasText(cmd.getGroupId())
                ? CommGuard.requireText(cmd.getGroupId(), "群组标识", 64) : "";
        if (!groupId.isEmpty()) {
            // 运营通常不是群成员：仅校验群存在/未解散（104019）+ 未封禁（104024），跳过成员与群禁言校验
            CommGroup group = groupPolicy.requireViewable(groupId);
            groupPolicy.requireWritable(group);
        }
        if (content.isEmpty() && images.isEmpty() && repostOf.isEmpty()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_EMPTY, "正文与图片不能同时为空");
        }
        if (content.length() > properties.getPostMaxLength()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_TOO_LONG,
                    "帖子正文不得超过 " + properties.getPostMaxLength() + " 字");
        }
        if (!repostOf.isEmpty()) {
            CommPost original = postRepository.findByPostId(repostOf)
                    .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "原帖不存在: " + repostOf));
            if (!original.getStatus().visible()) {
                throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "原帖不可见: " + repostOf);
            }
        }
        SensitiveLevel hit = sensitiveWordFilter.match(content);
        if (hit == SensitiveLevel.BLOCK) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_HIT, "内容命中拦截级敏感词");
        }
        Instant now = Instant.now(commClock);
        CommPost post = CommPost.builder()
                .postId(CommIdGenerator.postId())
                .userId(authorUserId)
                .content(content)
                .repostOfPostId(repostOf)
                .groupId(groupId)
                .groupPinned(false)
                .status(PostStatus.PUBLISHED)
                .source(PostSource.OPERATOR)
                .sensitiveHit(hit == SensitiveLevel.MANUAL)
                .reviewUser(operator)
                .reviewTime(now)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        postRepository.insert(post);
        saveImages(post.getPostId(), images, operator, now);
        linkTopics(post.getPostId(), content, operator, now);
        postStatRepository.ensure(post.getPostId(), authorUserId, now);
        // 副作用对齐 review(approved=true)，但不向作者发送「审核结果」通知
        adjustTopicCounts(topicIdsOf(post.getPostId()), 1);
        if (post.repost()) {
            postStatRepository.increaseShare(post.getRepostOfPostId(), 1, operator, now);
        }
        notificationDispatcher.notifyAll(CommMentionParser.parse(content), operator,
                NotificationType.MENTION, post.getPostId(), "帖子中提到了你");
        log.info("社区运营发帖（免审直发）: postId={}, authorUserId={}, operator={}, sensitiveHit={}",
                post.getPostId(), authorUserId, operator, hit != null);
        return toViews(List.of(post), null, Integer.MAX_VALUE, authors).get(0);
    }

    /**
     * 运营后台编辑帖子（US-037：仅运营来源、仅正文与图片、保持已发布）
     * <p>
     * 用户发布的帖子不允许通过该入口改写（104002），必须走内容处置（下架/恢复/强删）。
     *
     * @param cmd 运营编辑命令
     * @return 帖子视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPostView updateByOperator(CommOperatorPostCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String postId = CommGuard.requireText(cmd.getPostId(), "帖子标识", 64);
        CommPost post = requirePost(postId);
        if (!post.operatorSource()) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION,
                    "用户发布的帖子请使用内容处置（下架/恢复/强制删除）");
        }
        if (StringUtils.hasText(cmd.getAuthorUserId())
                && !cmd.getAuthorUserId().trim().equals(post.getUserId())) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION, "发布后不允许变更作者账号");
        }
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT,
                    "仅已发布的运营帖子可编辑，当前状态: " + post.getStatus());
        }
        String content = normalizeContent(cmd.getContent());
        List<String> images = normalizeImages(cmd.getImages());
        if (content.isEmpty() && images.isEmpty() && !post.repost()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_EMPTY, "正文与图片不能同时为空");
        }
        if (content.length() > properties.getPostMaxLength()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_TOO_LONG,
                    "帖子正文不得超过 " + properties.getPostMaxLength() + " 字");
        }
        SensitiveLevel hit = sensitiveWordFilter.match(content);
        if (hit == SensitiveLevel.BLOCK) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_HIT, "内容命中拦截级敏感词");
        }
        Instant now = Instant.now(commClock);
        List<String> oldTopicIds = topicIdsOf(postId);
        CommPost update = post.toBuilder()
                .content(content)
                .sensitiveHit(hit == SensitiveLevel.MANUAL)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        // 保持已发布的写入路径（与作者编辑重新送审区分，MKT-COMM-DSN-CR-006 §18.7）
        if (postRepository.updatePublishedContent(update, List.of(PostStatus.PUBLISHED)) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子状态已被修改，请刷新后重试");
        }
        postImageRepository.deleteByPostId(postId);
        saveImages(postId, images, operator, now);
        postTopicRepository.deleteByPostId(postId);
        linkTopics(postId, content, operator, now);
        adjustTopicCounts(oldTopicIds, -1);
        adjustTopicCounts(topicIdsOf(postId), 1);
        log.info("社区运营帖子编辑（保持已发布）: postId={}, operator={}", postId, operator);
        return detailView(null, postId, Integer.MAX_VALUE, true).getPost();
    }

    /**
     * 转发（US-008）
     *
     * @param cmd 转发命令（repostOfPostId 必填）
     * @return 转发帖视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPostView repost(CommPostCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        if (!StringUtils.hasText(cmd.getRepostOfPostId())) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "转发必须指定原帖");
        }
        banPolicy.requireCanInteract(userId);
        return create(cmd);
    }

    /**
     * 编辑帖子（US-002：作者编辑后重新进入待审核）
     *
     * @param cmd 编辑命令
     * @return 帖子视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPostView update(CommPostCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        String postId = CommGuard.requireText(cmd.getPostId(), "帖子标识", 64);
        CommPost post = requireOwnPost(postId, userId);
        if (!CommPost.editable(post.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT,
                    "当前状态不允许编辑: " + post.getStatus());
        }
        banPolicy.requireCanPublish(userId);
        String content = normalizeContent(cmd.getContent());
        List<String> images = normalizeImages(cmd.getImages());
        if (content.isEmpty() && images.isEmpty() && !post.repost()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_EMPTY, "正文与图片不能同时为空");
        }
        if (content.length() > properties.getPostMaxLength()) {
            throw new CommException(CommErrorCode.COMM_CONTENT_TOO_LONG,
                    "帖子正文不得超过 " + properties.getPostMaxLength() + " 字");
        }
        SensitiveLevel hit = sensitiveWordFilter.match(content);
        if (hit == SensitiveLevel.BLOCK) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_HIT, "内容命中拦截级敏感词");
        }
        Instant now = Instant.now(commClock);
        boolean wasPublished = post.getStatus() == PostStatus.PUBLISHED;
        List<String> oldTopicIds = topicIdsOf(postId);
        CommPost update = post.toBuilder()
                .content(content)
                .sensitiveHit(hit == SensitiveLevel.MANUAL)
                .modifyBy(userId)
                .modifyTime(now)
                .build();
        if (postRepository.updateContent(update,
                List.of(PostStatus.PENDING_REVIEW, PostStatus.PUBLISHED)) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子状态已被修改，请刷新后重试");
        }
        postImageRepository.deleteByPostId(postId);
        saveImages(postId, images, userId, now);
        postTopicRepository.deleteByPostId(postId);
        linkTopics(postId, content, userId, now);
        if (wasPublished) {
            adjustTopicCounts(oldTopicIds, -1);
        }
        log.info("社区帖子编辑后重新进入待审核: postId={}, userId={}", postId, userId);
        return detailView(userId, postId, Integer.MAX_VALUE).getPost();
    }

    /**
     * 作者删除帖子（US-002）
     *
     * @param viewer 当前用户
     * @param postId 帖子标识
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String viewer, String postId) {
        String userId = CommGuard.requireUserId(viewer);
        CommPost post = requireOwnPost(CommGuard.requireText(postId, "帖子标识", 64), userId);
        if (!CommPost.deletable(post.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子已删除");
        }
        deletePost(post, userId);
    }

    /**
     * 帖子详情（US-001 / US-004：全部图片 + 评论物理分页）
     *
     * @param viewer 当前用户（可为空：未登录浏览已发布帖子）
     * @param postId 帖子标识
     * @return 帖子详情
     */
    public CommPostDetailView detail(String viewer, String postId) {
        return detailView(viewer, CommGuard.requireText(postId, "帖子标识", 64), Integer.MAX_VALUE);
    }

    /**
     * 运营端帖子详情（不校验可见性、不累加浏览量）
     *
     * @param postId 帖子标识
     * @return 帖子详情
     */
    public CommPostDetailView mptDetail(String postId) {
        return detailView(null, CommGuard.requireText(postId, "帖子标识", 64), Integer.MAX_VALUE, true);
    }

    /**
     * 运营审核工作台列表（US-019：物理分页，可按状态/时间筛选）
     *
     * @param status    状态（可空）
     * @param source    内容来源（可空=不限，MKT-COMM-DSN-CR-006）
     * @param keyword   正文关键词（可空）
     * @param startTime 起始时间（可空）
     * @param endTime   结束时间（可空）
     * @param page      页码
     * @param size      页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> reviewList(PostStatus status, PostSource source, String keyword,
                                                 Instant startTime, Instant endTime, Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommGuard.validateTimeRange(startTime, endTime);
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(status)
                .source(source)
                .keyword(CommGuard.optionalText(keyword, "关键词", 64))
                .startTime(startTime)
                .endTime(endTime)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(toViews(result.getItems(), null, Integer.MAX_VALUE),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 审核帖子（US-003 / US-019）
     *
     * @param cmd 审核命令
     * @return 帖子视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommPostView review(CommReviewCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String postId = CommGuard.requireText(cmd.getTargetId(), "帖子标识", 64);
        boolean approved = Boolean.TRUE.equals(cmd.getApproved());
        String reason = approved ? null : CommGuard.requireText(cmd.getReason(), "拒绝原因", 255);
        CommPost post = requirePost(postId);
        if (!CommPost.reviewable(post.getStatus())) {
            throw new CommException(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED,
                    "该帖子已审核处理: " + postId);
        }
        Instant now = Instant.now(commClock);
        PostStatus target = approved ? PostStatus.PUBLISHED : PostStatus.REJECTED;
        if (postRepository.updateReview(postId, PostStatus.PENDING_REVIEW, target,
                operator, now, reason, operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED,
                    "该帖子已审核处理: " + postId);
        }
        if (approved) {
            postStatRepository.ensure(postId, operator, now);
            adjustTopicCounts(topicIdsOf(postId), 1);
            if (post.repost()) {
                postStatRepository.increaseShare(post.getRepostOfPostId(), 1, operator, now);
            }
            notificationDispatcher.notifyAll(CommMentionParser.parse(post.getContent()), operator,
                    NotificationType.MENTION, postId, "帖子中提到了你");
        }
        notificationDispatcher.notify(post.getUserId(), operator, NotificationType.POST_REVIEW, postId,
                approved ? "你的帖子审核通过" : "你的帖子审核未通过: " + reason);
        log.info("社区帖子审核完成: postId={}, approved={}, operator={}", postId, approved, operator);
        return detailView(null, postId, Integer.MAX_VALUE, true).getPost();
    }

    /**
     * 批量审核（US-019）
     *
     * @param cmd 批量审核命令
     * @return 批量结果
     */
    @Transactional(rollbackFor = Exception.class)
    public CommBatchReviewView batchReview(CommReviewCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        Set<String> ids = CommGuard.requireDistinctIds(cmd.getTargetIds(), "帖子标识", 100);
        int success = 0;
        List<String> failures = new ArrayList<>();
        for (String postId : ids) {
            try {
                review(CommReviewCmd.builder()
                        .targetId(postId)
                        .approved(cmd.getApproved())
                        .reason(cmd.getReason())
                        .operator(operator)
                        .build());
                success++;
            } catch (CommException exception) {
                failures.add(postId);
                log.warn("社区帖子批量审核跳过: postId={}, code={}", postId,
                        exception.getErrorCode().getCode());
            }
        }
        return CommBatchReviewView.builder()
                .success(success)
                .failed(failures.size())
                .failures(failures)
                .build();
    }

    /**
     * 下架帖子（US-022）
     *
     * @param postId   帖子标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void offline(String postId, String operator) {
        String postIdValue = CommGuard.requireText(postId, "帖子标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommPost post = requirePost(postIdValue);
        if (!CommPost.offlinable(post.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT,
                    "仅已发布帖子可下架: " + post.getStatus());
        }
        Instant now = Instant.now(commClock);
        if (postRepository.offline(postIdValue, PostStatus.PUBLISHED, operatorValue, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子状态已被修改，请刷新后重试");
        }
        adjustTopicCounts(topicIdsOf(postIdValue), -1);
        log.info("社区帖子下架: postId={}, operator={}", postIdValue, operatorValue);
    }

    /**
     * 恢复帖子（US-022：恢复展示，回原状态）
     *
     * @param postId   帖子标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void restore(String postId, String operator) {
        String postIdValue = CommGuard.requireText(postId, "帖子标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommPost post = requirePost(postIdValue);
        if (!CommPost.restorable(post.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT,
                    "仅已下架帖子可恢复: " + post.getStatus());
        }
        PostStatus restored = post.getPreOfflineStatus() == null
                ? PostStatus.PUBLISHED : post.getPreOfflineStatus();
        Instant now = Instant.now(commClock);
        if (postRepository.restore(postIdValue, restored, operatorValue, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子状态已被修改，请刷新后重试");
        }
        if (restored.visible()) {
            postStatRepository.ensure(postIdValue, operatorValue, now);
            adjustTopicCounts(topicIdsOf(postIdValue), 1);
        }
        log.info("社区帖子恢复: postId={}, restored={}, operator={}", postIdValue, restored, operatorValue);
    }

    /**
     * 强制删除（US-022：与作者自删区分，记录运营操作人）
     *
     * @param postId   帖子标识
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void forceDelete(String postId, String operator) {
        String postIdValue = CommGuard.requireText(postId, "帖子标识", 64);
        String operatorValue = CommGuard.requireOperator(operator);
        CommPost post = requirePost(postIdValue);
        if (!CommPost.deletable(post.getStatus())) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子已删除");
        }
        if (post.getStatus().visible() || post.getStatus() == PostStatus.OFFLINE) {
            adjustTopicCounts(topicIdsOf(postIdValue), -1);
        }
        deletePost(post, operatorValue);
        log.info("社区帖子强制删除: postId={}, operator={}", postIdValue, operatorValue);
    }

    /**
     * 帖子视图（供信息流/个人主页/搜索复用，物理分页结果批量装配）
     *
     * @param posts      帖子列表
     * @param viewer     当前用户（可为空）
     * @param imageLimit 图片展示上限
     * @return 帖子视图列表
     */
    public List<CommPostView> toViews(List<CommPost> posts, String viewer, int imageLimit) {
        if (posts == null || posts.isEmpty()) {
            return List.of();
        }
        // MKT-COMM-DSN-CR-005 §17.2：本批作者去重后一次批量解析（禁止 N+1）
        Map<String, CommUserRef> authors = authorResolver.resolve(
                posts.stream().map(CommPost::getUserId).collect(Collectors.toList()));
        return toViews(posts, viewer, imageLimit, authors);
    }

    /**
     * 帖子视图（作者信息由调用方预先批量解析，供详情请求合并「帖子作者 ∪ 评论作者」后复用）
     *
     * @param posts      帖子列表
     * @param viewer     当前用户（可为空）
     * @param imageLimit 图片展示上限
     * @param authorInfo 已解析的作者信息（可为空，缺失则不填作者字段）
     * @return 帖子视图列表
     */
    public List<CommPostView> toViews(List<CommPost> posts, String viewer, int imageLimit,
                                      Map<String, CommUserRef> authorInfo) {
        if (posts == null || posts.isEmpty()) {
            return List.of();
        }
        Map<String, CommUserRef> authorMap = authorInfo == null ? Map.of() : authorInfo;
        List<String> postIds = posts.stream().map(CommPost::getPostId).distinct().collect(Collectors.toList());
        Map<String, List<CommPostImage>> images = postImageRepository.findByPostIds(postIds);
        Map<String, List<String>> topicIds = postTopicRepository.findTopicIdsByPostIds(postIds);
        Set<String> allTopicIds = topicIds.values().stream()
                .flatMap(Collection::stream).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, String> topicNames = topicRepository.findByTopicIds(allTopicIds).stream()
                .collect(Collectors.toMap(CommTopic::getTopicId, CommTopic::getName, (left, right) -> left));
        Map<String, CommPostStat> stats = postStatRepository.findByPostIds(postIds);
        Map<String, CommPost> originals = loadOriginals(posts);
        Set<String> liked = StringUtils.hasText(viewer)
                ? likeRepository.findLikedTargetIds(viewer, TargetType.POST, postIds) : Set.of();
        Set<String> favorited = StringUtils.hasText(viewer)
                ? favoriteRepository.findFavoritedPostIds(viewer, postIds) : Set.of();
        Set<String> authors = posts.stream().map(CommPost::getUserId).collect(Collectors.toSet());
        Set<String> followed = StringUtils.hasText(viewer)
                ? followRepository.findFollowedUserIds(viewer, authors) : Set.of();
        List<CommPostView> views = new ArrayList<>(posts.size());
        for (CommPost post : posts) {
            List<String> postTopicIds = topicIds.getOrDefault(post.getPostId(), List.of());
            CommPost enriched = post.toBuilder()
                    .images(images.getOrDefault(post.getPostId(), List.of()))
                    .topicIds(postTopicIds)
                    .topicNames(postTopicIds.stream().map(topicNames::get)
                            .filter(java.util.Objects::nonNull).collect(Collectors.toList()))
                    .stat(stats.get(post.getPostId()))
                    .build();
            boolean originalDeleted = post.repost() && originalInvisible(originals.get(post.getRepostOfPostId()));
            views.add(CommViewAssembler.toPostView(enriched, imageLimit,
                    liked.contains(post.getPostId()),
                    favorited.contains(post.getPostId()),
                    followed.contains(post.getUserId()),
                    originalDeleted,
                    authorMap.get(post.getUserId())));
        }
        return views;
    }

    private CommPostDetailView detailView(String viewer, String postId, int imageLimit) {
        return detailView(viewer, postId, imageLimit, false);
    }

    private CommPostDetailView detailView(String viewer, String postId, int imageLimit, boolean mpt) {
        CommPost post = requirePost(postId);
        boolean self = StringUtils.hasText(viewer) && post.getUserId().equals(viewer);
        if (!mpt) {
            if (!post.getStatus().visible() && !self) {
                throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "帖子不存在或不可见: " + postId);
            }
            if (post.inGroup() && !self) {
                // 群帖详情公开只读：仅要求群存在且未解散，允许匿名/非成员（MKT-COMM-DSN-CR-005 §17.4）
                groupPolicy.requireViewable(post.getGroupId());
            }
            if (!self && StringUtils.hasText(viewer)
                    && blockRepository.existsEither(viewer, post.getUserId())) {
                throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，内容不可见");
            }
            if (!self) {
                postStatRepository.increaseView(postId, "system", Instant.now(commClock));
            }
        }
        CommPage<CommComment> commentPage = rootCommentPage(post, mpt);
        Set<String> authorIds = new LinkedHashSet<>();
        authorIds.add(post.getUserId());
        commentPage.getItems().forEach(comment -> authorIds.add(comment.getUserId()));
        // 详情请求：帖子作者 ∪ 本页评论作者合并后只调用一次（MKT-COMM-DSN-CR-005 §17.2）
        Map<String, CommUserRef> authors = authorResolver.resolve(authorIds);
        CommPostView view = toViews(List.of(post), viewer, imageLimit, authors).get(0);
        CommPageView<CommCommentView> comments = toCommentViews(commentPage, viewer, authors);
        return CommPostDetailView.builder().post(view).comments(comments).build();
    }

    private CommPage<CommComment> rootCommentPage(CommPost post, boolean mpt) {
        if (!mpt && !post.getStatus().visible()) {
            return CommPage.empty(0, properties.getPageSizeDefault());
        }
        return commentRepository.search(CommCommentQuery.builder()
                .bizType(BizType.POST)
                .bizId(post.getPostId())
                .rootId("0")
                .status(CommentStatus.VISIBLE)
                .page(0)
                .size(properties.getPageSizeDefault())
                .build());
    }

    private CommPageView<CommCommentView> toCommentViews(CommPage<CommComment> page, String viewer,
                                                         Map<String, CommUserRef> authors) {
        List<String> rootIds = page.getItems().stream().map(CommComment::getCommentId).collect(Collectors.toList());
        Map<String, Long> replyCounts = commentRepository.countRepliesByRootIds(rootIds);
        Set<String> liked = StringUtils.hasText(viewer)
                ? likeRepository.findLikedTargetIds(viewer, TargetType.COMMENT, rootIds) : Set.of();
        Map<String, CommUserRef> authorMap = authors == null ? Map.of() : authors;
        List<CommCommentView> views = page.getItems().stream()
                .map(comment -> CommViewAssembler.toCommentView(comment,
                        liked.contains(comment.getCommentId()),
                        replyCounts.getOrDefault(comment.getCommentId(), 0L),
                        authorMap.get(comment.getUserId())))
                .collect(Collectors.toList());
        return CommPageView.of(views, page.getTotal(), page.getPage(), page.getSize(), item -> item);
    }

    private void deletePost(CommPost post, String operator) {
        Instant now = Instant.now(commClock);
        if (postRepository.delete(post.getPostId(),
                List.of(PostStatus.DRAFT, PostStatus.PENDING_REVIEW, PostStatus.PUBLISHED,
                        PostStatus.REJECTED, PostStatus.OFFLINE), operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_STATE_CONFLICT, "帖子状态已被修改，请刷新后重试");
        }
        if (post.getStatus().visible()) {
            adjustTopicCounts(topicIdsOf(post.getPostId()), -1);
        }
        log.info("社区帖子删除: postId={}, operator={}", post.getPostId(), operator);
    }

    private CommPost requirePost(String postId) {
        return postRepository.findByPostId(postId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                        "帖子不存在: " + postId));
    }

    private CommPost requireOwnPost(String postId, String userId) {
        CommPost post = requirePost(postId);
        if (!post.getUserId().equals(userId)) {
            throw new CommException(CommErrorCode.COMM_NO_PERMISSION, "只能操作自己的帖子");
        }
        return post;
    }

    private String normalizeContent(String content) {
        return content == null ? "" : content.trim();
    }

    private List<String> normalizeImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String url : images) {
            if (!StringUtils.hasText(url)) {
                continue;
            }
            result.add(CommGuard.requireText(url, "图片地址", 512));
        }
        return result;
    }

    private void saveImages(String postId, List<String> urls, String operator, Instant now) {
        if (urls.isEmpty()) {
            return;
        }
        List<CommPostImage> images = new ArrayList<>(urls.size());
        for (int index = 0; index < urls.size(); index++) {
            images.add(CommPostImage.builder().postId(postId).url(urls.get(index)).sortNo(index).build());
        }
        postImageRepository.insertBatch(images, operator, now);
    }

    private void linkTopics(String postId, String content, String operator, Instant now) {
        Set<String> names = CommTopicNameParser.parse(content);
        if (names.isEmpty()) {
            return;
        }
        Set<String> topicIds = new LinkedHashSet<>();
        for (String name : names) {
            CommTopic topic = topicRepository.findByName(name).orElseGet(() -> createTopic(name, operator, now));
            if (topic.banned()) {
                throw new CommException(CommErrorCode.COMM_TOPIC_BANNED, "话题已封禁: " + name);
            }
            topicIds.add(topic.getTopicId());
        }
        postTopicRepository.insertBatch(postId, topicIds, operator, now);
    }

    private CommTopic createTopic(String name, String operator, Instant now) {
        CommTopic topic = CommTopic.builder()
                .topicId(CommIdGenerator.topicId())
                .name(name)
                .description(null)
                .postCount(0)
                .top(false)
                .status(TopicStatus.NORMAL)
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        topicRepository.insert(topic);
        return topic;
    }

    private List<String> topicIdsOf(String postId) {
        return postTopicRepository.findTopicIdsByPostIds(List.of(postId))
                .getOrDefault(postId, List.of());
    }

    private void adjustTopicCounts(Collection<String> topicIds, int delta) {
        if (topicIds == null || topicIds.isEmpty()) {
            return;
        }
        topicIds.forEach(topicId -> topicRepository.increasePostCount(topicId, delta));
    }

    private Map<String, CommPost> loadOriginals(List<CommPost> posts) {
        List<String> originalIds = posts.stream().filter(CommPost::repost)
                .map(CommPost::getRepostOfPostId).distinct().collect(Collectors.toList());
        if (originalIds.isEmpty()) {
            return Map.of();
        }
        return postRepository.findByPostIds(originalIds).stream()
                .collect(Collectors.toMap(CommPost::getPostId, post -> post,
                        (left, right) -> left, LinkedHashMap::new));
    }

    private boolean originalInvisible(CommPost original) {
        return original == null || !original.getStatus().visible();
    }
}

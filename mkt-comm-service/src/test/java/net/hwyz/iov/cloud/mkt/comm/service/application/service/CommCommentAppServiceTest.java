package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentBatchReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommCommentQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import net.hwyz.iov.cloud.mkt.comm.service.support.InteractionFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 评论应用服务单元测试（US-004 / US-020）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("评论应用服务")
class CommCommentAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommCommentRepository commentRepository;
    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommPostStatRepository postStatRepository;
    @Mock
    private CommLikeRepository likeRepository;
    @Mock
    private CommBlockRepository blockRepository;
    @Mock
    private CommSensitiveWordFilter sensitiveWordFilter;
    @Mock
    private CommBanPolicy banPolicy;
    @Mock
    private CommGroupPolicy groupPolicy;
    @Mock
    private CommNotificationDispatcher notificationDispatcher;
    @Mock
    private CommAuthorResolver authorResolver;
    @Mock
    private PlatformTransactionManager transactionManager;

    private InteractionFixtures.ActivityGatewayStub activityGateway;

    private InteractionFixtures.InMemoryCounter activityCounter;

    private CommCommentAppService commentAppService;

    @BeforeEach
    void setUp() {
        activityGateway = new InteractionFixtures.ActivityGatewayStub();
        activityCounter = new InteractionFixtures.InMemoryCounter();
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        commentAppService = newService(false);
        when(authorResolver.resolve(any())).thenReturn(Map.of());
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(CommPost.builder()
                .postId("cp_1").userId("u1").status(PostStatus.PUBLISHED).build()));
    }

    private CommCommentAppService newService(boolean autoPass) {
        return new CommCommentAppService(commentRepository, likeRepository, blockRepository,
                sensitiveWordFilter, banPolicy, notificationDispatcher, authorResolver,
                InteractionFixtures.registry(postRepository, postStatRepository, groupPolicy,
                        activityGateway, activityCounter, autoPass),
                new CommProperties(), transactionManager, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("一级评论直接展示并回写计数、通知帖子作者")
    void 一级评论() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        CommCommentView view = commentAppService.create(CommCommentCmd.builder()
                .postId("cp_1").content("说得好").operator("u2").build());
        assertEquals(CommentStatus.VISIBLE.name(), view.getStatus());
        assertEquals("0", view.getRootId());
        verify(postStatRepository).increaseComment(eq("cp_1"), eq(1), eq("u2"), any());
        verify(notificationDispatcher).notify(eq("u1"), eq("u2"), eq(NotificationType.COMMENT),
                eq("cp_1"), anyString());
    }

    @Test
    @DisplayName("楼中楼记录 rootId 与 parentId 并通知被回复人")
    void 楼中楼回复() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        when(commentRepository.findByCommentId("cc_1")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_1").postId("cp_1").userId("u3")
                .rootId("0").parentId("0")
                .content("一级").status(CommentStatus.VISIBLE).build()));
        when(commentRepository.findByCommentId("cc_2")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_2").postId("cp_1").userId("u2")
                .rootId("cc_1").parentId("cc_1")
                .content("一级回复").status(CommentStatus.VISIBLE).build()));
        ArgumentCaptor<CommComment> captor = ArgumentCaptor.forClass(CommComment.class);

        commentAppService.create(CommCommentCmd.builder()
                .postId("cp_1").content("回复二级").parentId("cc_1").operator("u2").build());
        verify(commentRepository).insert(captor.capture());
        assertEquals("cc_1", captor.getValue().getRootId());
        assertEquals("cc_1", captor.getValue().getParentId());
        assertEquals("u3", captor.getValue().getReplyToUserId());

        commentAppService.create(CommCommentCmd.builder()
                .postId("cp_1").content("楼中楼").parentId("cc_2").operator("u4").build());
        verify(commentRepository, org.mockito.Mockito.times(2)).insert(captor.capture());
        assertEquals("cc_1", captor.getValue().getRootId());
        assertEquals("cc_2", captor.getValue().getParentId());
        verify(notificationDispatcher).notify(eq("u2"), eq("u4"), eq(NotificationType.REPLY),
                eq("cp_1"), anyString());
    }

    @Test
    @DisplayName("父评论不可见时拒绝回复")
    void 父评论不可见() {
        when(commentRepository.findByCommentId("cc_9")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_9").postId("cp_1").userId("u3")
                .status(CommentStatus.HIDDEN).build()));
        CommException exception = assertThrows(CommException.class,
                () -> commentAppService.create(CommCommentCmd.builder()
                        .postId("cp_1").content("回复").parentId("cc_9").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_COMMENT_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("命中转人工敏感词进入待审核且不计数")
    void 待审核评论() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.MANUAL);
        CommCommentView view = commentAppService.create(CommCommentCmd.builder()
                .postId("cp_1").content("含广告").operator("u2").build());
        assertEquals(CommentStatus.PENDING.name(), view.getStatus());
        verify(postStatRepository, never()).increaseComment(anyString(), org.mockito.ArgumentMatchers.anyInt(),
                anyString(), any());
        verify(notificationDispatcher, never()).notify(anyString(), anyString(), any(), anyString(), anyString());
    }

    @Test
    @DisplayName("评论返回体：单条作者解析一次并装配昵称/头像（MKT-COMM-DSN-CR-005）")
    void 评论创建装配作者() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u2", net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef.builder()
                        .userId("u2").nickname("小星").avatarUrl("https://oss/u2.png").build()));

        CommCommentView view = commentAppService.create(CommCommentCmd.builder()
                .postId("cp_1").content("说得好").operator("u2").build());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.Collection<String>> captor =
                ArgumentCaptor.forClass(java.util.Collection.class);
        verify(authorResolver, org.mockito.Mockito.times(1)).resolve(captor.capture());
        assertEquals(List.of("u2"), new java.util.ArrayList<>(captor.getValue()));
        assertEquals("小星", view.getAuthorName());
        assertEquals("https://oss/u2.png", view.getAuthorAvatarUrl());
    }

    @Test
    @DisplayName("楼中楼列表：本页评论作者仅一次批量解析")
    void 回复列表作者批量一次() {
        when(commentRepository.findByCommentId("cc_root")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_root").postId("cp_1").userId("u1")
                .rootId("0").parentId("0").status(CommentStatus.VISIBLE).build()));
        when(commentRepository.search(any())).thenReturn(new CommPage<>(List.of(
                CommComment.builder().commentId("cc_1").postId("cp_1").userId("u2")
                        .rootId("cc_root").parentId("cc_root").content("a")
                        .status(CommentStatus.VISIBLE).createTime(NOW).build(),
                CommComment.builder().commentId("cc_2").postId("cp_1").userId("u2")
                        .rootId("cc_root").parentId("cc_root").content("b")
                        .status(CommentStatus.VISIBLE).createTime(NOW).build()),
                2, 0, 10));
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u2", net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef.builder()
                        .userId("u2").nickname("小星").build()));

        CommPageView<CommCommentView> page = commentAppService.replies("u1", "cc_root", 0, 10);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.Collection<String>> captor =
                ArgumentCaptor.forClass(java.util.Collection.class);
        verify(authorResolver, org.mockito.Mockito.times(1)).resolve(captor.capture());
        assertEquals(2, captor.getValue().size(), "重复作者去重后仅一个 userId");
        assertEquals("小星", page.getItems().get(0).getAuthorName());
        assertEquals("小星", page.getItems().get(1).getAuthorName());
        assertEquals(null, page.getItems().get(0).getAuthorAvatarUrl());
    }

    @Test
    @DisplayName("非作者删除评论被拒绝")
    void 越权删除() {
        when(commentRepository.findByCommentId("cc_1")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_1").postId("cp_1").userId("u1")
                .status(CommentStatus.VISIBLE).build()));
        CommException exception = assertThrows(CommException.class,
                () -> commentAppService.delete("u2", "cc_1"));
        assertEquals(CommErrorCode.COMM_NO_PERMISSION.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("活动评论先审后发：待审不计数、不通知作者、不校验拉黑")
    void 活动评论先审后发() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        CommCommentView view = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_1").content("活动不错").operator("u2").build());
        assertEquals(CommentStatus.PENDING.name(), view.getStatus());
        assertEquals("ACTIVITY", view.getBizType());
        assertEquals("ca_1", view.getBizId());
        assertNull(view.getPostId());
        assertEquals(0L, activityCounter.commentCount("ca_1"));
        verify(postStatRepository, never()).increaseComment(anyString(), anyInt(), anyString(), any());
        verify(blockRepository, never()).existsEither(anyString(), anyString());
        verify(notificationDispatcher, never()).notify(anyString(), anyString(), any(), anyString(),
                anyString());
    }

    @Test
    @DisplayName("机审直通开关打开时活动评论直发并计入活动统计")
    void 活动机审直通() {
        commentAppService = newService(true);
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        CommCommentView view = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_1").content("活动不错").operator("u2").build());
        assertEquals(CommentStatus.VISIBLE.name(), view.getStatus());
        assertEquals(1L, activityCounter.commentCount("ca_1"));
        verify(postStatRepository, never()).increaseComment(anyString(), anyInt(), anyString(), any());
        verify(notificationDispatcher, never()).notify(anyString(), anyString(), any(), anyString(),
                anyString());
    }

    @Test
    @DisplayName("活动评论命中转人工级敏感词仍待审")
    void 活动评论敏感词转人工() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.MANUAL);
        CommCommentView view = commentAppService.create(CommCommentCmd.builder()
                .bizType(BizType.ACTIVITY).bizId("ca_1").content("敏感").operator("u2").build());
        assertEquals(CommentStatus.PENDING.name(), view.getStatus());
        assertEquals(0L, activityCounter.commentCount("ca_1"));
    }

    @Test
    @DisplayName("活动评论命中拦截级敏感词拒绝且不落库")
    void 活动评论拦截() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.BLOCK);
        CommException exception = assertThrows(CommException.class,
                () -> commentAppService.create(CommCommentCmd.builder()
                        .bizType(BizType.ACTIVITY).bizId("ca_1").content("违规").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_SENSITIVE_HIT.getCode(), exception.getErrorCode().getCode());
        verify(commentRepository, never()).insert(any());
    }

    @Test
    @DisplayName("活动评论审核通过后计数 +1，且不影响帖子统计")
    void 活动评论审核通过() {
        when(commentRepository.findByCommentId("cc_a")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_a").bizType(BizType.ACTIVITY).bizId("ca_1").userId("u2")
                .content("内容").rootId("0").parentId("0").replyToUserId("")
                .likeCount(0L).status(CommentStatus.PENDING).build()));
        when(commentRepository.updateStatus(eq("cc_a"), eq(CommentStatus.PENDING),
                eq(CommentStatus.VISIBLE), eq("op"), any())).thenReturn(1);
        CommCommentView view = commentAppService.review(CommReviewCmd.builder()
                .targetId("cc_a").approved(true).operator("op").build());
        assertEquals(CommentStatus.VISIBLE.name(), view.getStatus());
        assertEquals(1L, activityCounter.commentCount("ca_1"));
        verify(postStatRepository, never()).increaseComment(anyString(), anyInt(), anyString(), any());
    }

    @Test
    @DisplayName("楼中楼跨互动目标拒绝（父评论属于另一活动）")
    void 楼中楼跨目标拒绝() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        when(commentRepository.findByCommentId("cc_b")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_b").bizType(BizType.ACTIVITY).bizId("ca_2").userId("u3")
                .content("另一活动").rootId("0").parentId("0")
                .status(CommentStatus.VISIBLE).build()));
        CommException exception = assertThrows(CommException.class,
                () -> commentAppService.create(CommCommentCmd.builder()
                        .bizType(BizType.ACTIVITY).bizId("ca_1").content("回复")
                        .parentId("cc_b").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_COMMENT_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("批量审核部分成功返回失败明细")
    void 批量审核部分成功() {
        when(commentRepository.findByCommentId("cc_1")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_1").bizType(BizType.ACTIVITY).bizId("ca_1").userId("u2")
                .content("内容").rootId("0").parentId("0").replyToUserId("")
                .likeCount(0L).status(CommentStatus.PENDING).build()));
        when(commentRepository.findByCommentId("cc_2")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_2").bizType(BizType.ACTIVITY).bizId("ca_1").userId("u2")
                .content("已处理").rootId("0").parentId("0").replyToUserId("")
                .likeCount(0L).status(CommentStatus.VISIBLE).build()));
        when(commentRepository.updateStatus(eq("cc_1"), eq(CommentStatus.PENDING),
                eq(CommentStatus.VISIBLE), eq("op"), any())).thenReturn(1);
        CommBatchReviewView view = commentAppService.reviewBatch(CommCommentBatchReviewCmd.builder()
                .commentIds(List.of("cc_1", "cc_2")).approved(true).operator("op").build());
        assertEquals(1, view.getSuccess());
        assertEquals(1, view.getFailed());
        assertEquals(List.of("cc_2"), view.getFailures());
    }

    @Test
    @DisplayName("批量审核：每条独立开启 REQUIRES_NEW 事务（避免自调用绕过代理）")
    void 批量审核独立事务() {
        when(commentRepository.findByCommentId("cc_1")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_1").bizType(BizType.ACTIVITY).bizId("ca_1").userId("u2")
                .content("内容").rootId("0").parentId("0").replyToUserId("")
                .likeCount(0L).status(CommentStatus.PENDING).build()));
        when(commentRepository.findByCommentId("cc_2")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_2").bizType(BizType.ACTIVITY).bizId("ca_1").userId("u2")
                .content("内容2").rootId("0").parentId("0").replyToUserId("")
                .likeCount(0L).status(CommentStatus.PENDING).build()));
        when(commentRepository.updateStatus(anyString(), eq(CommentStatus.PENDING),
                eq(CommentStatus.VISIBLE), eq("op"), any())).thenReturn(1);
        commentAppService.reviewBatch(CommCommentBatchReviewCmd.builder()
                .commentIds(List.of("cc_1", "cc_2")).approved(true).operator("op").build());
        verify(transactionManager, org.mockito.Mockito.times(2)).getTransaction(any());
        assertEquals(2L, activityCounter.commentCount("ca_1"));
    }

    @Test
    @DisplayName("本人待审可见：查询条件携带 viewer，他人列表只查可见")
    void 本人待审可见() {
        when(commentRepository.search(any())).thenReturn(CommPage.empty(0, 10));
        commentAppService.listByTarget("u2", BizType.ACTIVITY, "ca_1", 0, 10);
        ArgumentCaptor<CommCommentQuery> captor = ArgumentCaptor.forClass(CommCommentQuery.class);
        verify(commentRepository).search(captor.capture());
        assertEquals("u2", captor.getValue().getIncludePendingForUser());
        assertEquals(BizType.ACTIVITY, captor.getValue().getBizType());
        assertEquals("ca_1", captor.getValue().getBizId());

        commentAppService.listByTarget(null, BizType.ACTIVITY, "ca_1", 0, 10);
        verify(commentRepository, org.mockito.Mockito.times(2)).search(captor.capture());
        assertNull(captor.getValue().getIncludePendingForUser());
    }

    @Test
    @DisplayName("楼中楼回复列表：本人可见自己的待审回复，他人只查可见")
    void 楼中楼本人待审可见() {
        when(commentRepository.findByCommentId("cc_root")).thenReturn(Optional.of(CommComment.builder()
                .commentId("cc_root").bizType(BizType.ACTIVITY).bizId("ca_1").userId("u3")
                .content("根评论").rootId("0").parentId("0")
                .status(CommentStatus.VISIBLE).build()));
        when(commentRepository.search(any())).thenReturn(CommPage.empty(0, 10));

        commentAppService.replies("u2", "cc_root", 0, 10);
        ArgumentCaptor<CommCommentQuery> captor = ArgumentCaptor.forClass(CommCommentQuery.class);
        verify(commentRepository).search(captor.capture());
        assertEquals("u2", captor.getValue().getIncludePendingForUser());
        assertNull(captor.getValue().getStatus());
        assertEquals("cc_root", captor.getValue().getRootId());

        commentAppService.replies(null, "cc_root", 0, 10);
        verify(commentRepository, org.mockito.Mockito.times(2)).search(captor.capture());
        assertNull(captor.getValue().getIncludePendingForUser());
        assertNull(captor.getValue().getStatus());
    }
}

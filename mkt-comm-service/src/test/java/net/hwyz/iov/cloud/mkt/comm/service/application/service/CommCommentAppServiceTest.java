package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

    private CommCommentAppService commentAppService;

    @BeforeEach
    void setUp() {
        commentAppService = new CommCommentAppService(commentRepository, postRepository, postStatRepository,
                likeRepository, blockRepository, sensitiveWordFilter, banPolicy, groupPolicy,
                notificationDispatcher, authorResolver, new CommProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
        when(authorResolver.resolve(any())).thenReturn(Map.of());
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(CommPost.builder()
                .postId("cp_1").userId("u1").status(PostStatus.PUBLISHED).build()));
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
}

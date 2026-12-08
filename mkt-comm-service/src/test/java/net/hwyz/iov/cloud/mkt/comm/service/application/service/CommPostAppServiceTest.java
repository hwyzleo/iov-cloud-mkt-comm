package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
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
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 帖子应用服务单元测试（MKT-COMM-DSN-CR-001 §4 / US-001、US-002、US-003、US-022）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("帖子应用服务")
class CommPostAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommPostImageRepository postImageRepository;
    @Mock
    private CommPostTopicRepository postTopicRepository;
    @Mock
    private CommTopicRepository topicRepository;
    @Mock
    private CommPostStatRepository postStatRepository;
    @Mock
    private CommCommentRepository commentRepository;
    @Mock
    private CommLikeRepository likeRepository;
    @Mock
    private CommFavoriteRepository favoriteRepository;
    @Mock
    private CommFollowRepository followRepository;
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

    private CommPostAppService postAppService;

    private CommProperties properties;

    @BeforeEach
    void setUp() {
        properties = new CommProperties();
        postAppService = new CommPostAppService(postRepository, postImageRepository, postTopicRepository,
                topicRepository, postStatRepository, commentRepository, likeRepository, favoriteRepository,
                followRepository, blockRepository, sensitiveWordFilter, banPolicy, groupPolicy,
                notificationDispatcher, authorResolver, properties, Clock.fixed(NOW, ZoneOffset.UTC));
        when(authorResolver.resolve(any())).thenReturn(Map.of());
    }

    @Test
    @DisplayName("正文与图片均为空拒绝提交")
    void 内容为空() {
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.create(CommPostCmd.builder().operator("u1").build()));
        assertEquals(CommErrorCode.COMM_CONTENT_EMPTY.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("正文超过 500 字拒绝提交")
    void 正文超限() {
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.create(CommPostCmd.builder()
                        .operator("u1").content("啊".repeat(501)).build()));
        assertEquals(CommErrorCode.COMM_CONTENT_TOO_LONG.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("命中拦截级敏感词拒绝提交")
    void 敏感词拦截() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.BLOCK);
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.create(CommPostCmd.builder().operator("u1").content("违规").build()));
        assertEquals(CommErrorCode.COMM_SENSITIVE_HIT.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).insert(any());
    }

    @Test
    @DisplayName("命中转人工级敏感词进入待审核并标记")
    void 转人工审核() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.MANUAL);
        AtomicReference<CommPost> saved = new AtomicReference<>();
        doAnswer(invocation -> {
            saved.set(invocation.getArgument(0));
            return null;
        }).when(postRepository).insert(any());
        stubDetailLookup(() -> Optional.ofNullable(saved.get()));
        CommPostView view = postAppService.create(CommPostCmd.builder()
                .operator("u1").content("含广告文案").build());
        assertEquals(PostStatus.PENDING_REVIEW.name(), view.getStatus());
        assertTrue(saved.get().getSensitiveHit());
    }

    @Test
    @DisplayName("群内发帖：校验群成员/禁言/群状态并写入 groupId")
    void 群内发帖() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        AtomicReference<CommPost> saved = new AtomicReference<>();
        doAnswer(invocation -> {
            saved.set(invocation.getArgument(0));
            return null;
        }).when(postRepository).insert(any());
        stubDetailLookup(() -> Optional.ofNullable(saved.get()));
        CommPostView view = postAppService.create(CommPostCmd.builder()
                .operator("u1").groupId("g1").content("群内动态").build());
        verify(groupPolicy).requireCanPublishInGroup("g1", "u1");
        assertEquals("g1", saved.get().getGroupId());
        assertEquals("g1", view.getGroupId());
    }

    @Test
    @DisplayName("群内发帖：群禁言中拒绝提交")
    void 群内禁言拒绝发帖() {
        doThrow(new CommException(CommErrorCode.COMM_GROUP_MEMBER_MUTED, "禁言中"))
                .when(groupPolicy).requireCanPublishInGroup("g1", "u1");
        CommException exception = assertThrows(CommException.class, () -> postAppService.create(
                CommPostCmd.builder().operator("u1").groupId("g1").content("群内动态").build()));
        assertEquals(CommErrorCode.COMM_GROUP_MEMBER_MUTED.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).insert(any());
    }

    @Test
    @DisplayName("群内帖子详情：非成员/匿名可读（MKT-COMM-DSN-CR-005）")
    void 非成员可读群帖详情() {
        stubDetailLookup(() -> Optional.of(
                post("cp_1", "u1", PostStatus.PUBLISHED).toBuilder().groupId("g1").build()));
        CommPostDetailView detail = postAppService.detail(null, "cp_1");
        assertEquals("cp_1", detail.getPost().getPostId());
        verify(groupPolicy).requireViewable("g1");
        verify(groupPolicy, never()).requireMember(any(), any());
    }

    @Test
    @DisplayName("帖子列表：本批作者去重后仅一次批量解析并装配昵称/头像")
    void 列表作者批量一次() {
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u1", CommUserRef.builder().userId("u1").nickname("阿耀")
                        .avatarUrl("https://oss/u1.png").build()));
        when(postImageRepository.findByPostIds(any())).thenReturn(Map.of());
        when(postTopicRepository.findTopicIdsByPostIds(any())).thenReturn(Map.of());
        when(topicRepository.findByTopicIds(any())).thenReturn(List.of());
        when(postStatRepository.findByPostIds(any())).thenReturn(Map.of());
        List<CommPostView> views = postAppService.toViews(List.of(
                post("cp_1", "u1", PostStatus.PUBLISHED),
                post("cp_2", "u1", PostStatus.PUBLISHED),
                post("cp_3", "u2", PostStatus.PUBLISHED)), null, 9);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.Collection<String>> captor =
                ArgumentCaptor.forClass(java.util.Collection.class);
        verify(authorResolver, org.mockito.Mockito.times(1)).resolve(captor.capture());
        assertEquals(List.of("u1", "u1", "u2"), new java.util.ArrayList<>(captor.getValue()));
        assertEquals("阿耀", views.get(0).getAuthorName());
        assertEquals("https://oss/u1.png", views.get(0).getAuthorAvatarUrl());
        assertEquals("阿耀", views.get(1).getAuthorName());
        assertEquals(null, views.get(2).getAuthorName(), "未命中作者静默 null");
    }

    @Test
    @DisplayName("帖子详情：帖子作者与评论作者合并后仅一次批量解析")
    void 详情作者合并一次() {
        stubDetailLookup(() -> Optional.of(post("cp_1", "u1", PostStatus.PUBLISHED)));
        when(commentRepository.search(any())).thenReturn(new CommPage<>(List.of(
                CommComment.builder().commentId("cc_1").postId("cp_1").userId("u2")
                        .content("评论").rootId("0").parentId("0").replyToUserId("")
                        .likeCount(0L).status(net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus.VISIBLE)
                        .createTime(NOW).build()),
                1, 0, properties.getPageSizeDefault()));
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u1", CommUserRef.builder().userId("u1").nickname("阿耀").build(),
                "u2", CommUserRef.builder().userId("u2").nickname("小星").build()));

        CommPostDetailView detail = postAppService.detail(null, "cp_1");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<java.util.Collection<String>> captor =
                ArgumentCaptor.forClass(java.util.Collection.class);
        verify(authorResolver, org.mockito.Mockito.times(1)).resolve(captor.capture());
        assertEquals(Set.of("u1", "u2"), new java.util.LinkedHashSet<>(captor.getValue()));
        assertEquals("阿耀", detail.getPost().getAuthorName());
        assertEquals("小星", detail.getComments().getItems().get(0).getAuthorName());
    }

    @Test
    @DisplayName("非作者编辑被拒绝")
    void 越权编辑() {
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(post("cp_1", "u1", PostStatus.PUBLISHED)));
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.update(CommPostCmd.builder()
                        .postId("cp_1").operator("u2").content("改内容").build()));
        assertEquals(CommErrorCode.COMM_NO_PERMISSION.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("审核通过回写话题计数并通知作者")
    void 审核通过() {
        stubDetailLookup(() -> Optional.of(post("cp_1", "u1", PostStatus.PENDING_REVIEW)));
        when(postRepository.findByPostId("cp_1"))
                .thenReturn(Optional.of(post("cp_1", "u1", PostStatus.PENDING_REVIEW)));
        when(postRepository.updateReview(eq("cp_1"), eq(PostStatus.PENDING_REVIEW), eq(PostStatus.PUBLISHED),
                eq("op"), any(), isNull(), eq("op"), any())).thenReturn(1);
        when(postTopicRepository.findTopicIdsByPostIds(any())).thenReturn(Map.of("cp_1", List.of("ct_1")));
        postAppService.review(CommReviewCmd.builder()
                .targetId("cp_1").approved(true).operator("op").build());
        verify(postStatRepository).ensure(eq("cp_1"), eq("op"), any());
        verify(topicRepository).increasePostCount("ct_1", 1);
        verify(notificationDispatcher).notify(eq("u1"), eq("op"), any(), eq("cp_1"), anyString());
    }

    @Test
    @DisplayName("重复审核返回已处理")
    void 重复审核() {
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(post("cp_1", "u1", PostStatus.PUBLISHED)));
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.review(CommReviewCmd.builder()
                        .targetId("cp_1").approved(true).operator("op").build()));
        assertEquals(CommErrorCode.COMM_REVIEW_ALREADY_HANDLED.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("下架扣减话题计数，恢复回写")
    void 下架与恢复() {
        CommPost published = post("cp_1", "u1", PostStatus.PUBLISHED);
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(published));
        when(postRepository.offline(eq("cp_1"), eq(PostStatus.PUBLISHED), eq("op"), any())).thenReturn(1);
        when(postTopicRepository.findTopicIdsByPostIds(any())).thenReturn(Map.of("cp_1", List.of("ct_1")));
        postAppService.offline("cp_1", "op");
        verify(topicRepository).increasePostCount("ct_1", -1);

        CommPost offline = post("cp_1", "u1", PostStatus.OFFLINE).toBuilder()
                .preOfflineStatus(PostStatus.PUBLISHED).build();
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(offline));
        when(postRepository.restore(eq("cp_1"), eq(PostStatus.PUBLISHED), eq("op"), any())).thenReturn(1);
        postAppService.restore("cp_1", "op");
        verify(topicRepository).increasePostCount("ct_1", 1);
    }

    private void stubDetailLookup(java.util.function.Supplier<Optional<CommPost>> supplier) {
        when(postRepository.findByPostId(anyString())).thenAnswer(invocation -> supplier.get());
        when(postImageRepository.findByPostIds(any())).thenReturn(Map.of());
        when(postTopicRepository.findTopicIdsByPostIds(any())).thenReturn(Map.of());
        when(topicRepository.findByTopicIds(any())).thenReturn(List.of());
        when(postStatRepository.findByPostIds(any())).thenReturn(Map.of());
        when(favoriteRepository.findFavoritedPostIds(anyString(), any())).thenReturn(Set.of());
        when(followRepository.findFollowedUserIds(anyString(), any())).thenReturn(Set.of());
        when(likeRepository.findLikedTargetIds(anyString(), any(), any())).thenReturn(Set.of());
        when(commentRepository.search(any())).thenReturn(CommPage.empty(0, properties.getPageSizeDefault()));
        when(commentRepository.countRepliesByRootIds(any())).thenReturn(Map.of());
    }

    private CommPost post(String postId, String userId, PostStatus status) {
        return CommPost.builder()
                .postId(postId)
                .userId(userId)
                .content("内容")
                .status(status)
                .repostOfPostId("")
                .sensitiveHit(false)
                .createTime(NOW)
                .modifyTime(NOW)
                .build();
    }
}

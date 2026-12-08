package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommOperatorPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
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

    // ==================== 运营后台发帖 / 编辑（MKT-COMM-DSN-CR-006 US-037） ====================

    @Test
    @DisplayName("运营发帖：免审直发、来源标记、审核字段与话题计数回写")
    void 运营发帖免审直发() {
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u_author", CommUserRef.builder().userId("u_author").nickname("官方小助手").build()));
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        stubInsertCapture();
        stubDetailLookup(this::savedPost);
        when(postTopicRepository.findTopicIdsByPostIds(any())).thenAnswer(invocation -> {
            List<String> ids = invocation.getArgument(0);
            return Map.of(ids.get(0), List.of("ct_1"));
        });

        CommPostView view = postAppService.createByOperator(CommOperatorPostCmd.builder()
                .authorUserId("u_author").operator("op_admin").content("官方公告").build());

        CommPost saved = savedPost().orElseThrow();
        assertEquals(PostStatus.PUBLISHED, saved.getStatus(), "运营发帖免审直发");
        assertEquals(PostSource.OPERATOR, saved.getSource());
        assertEquals("u_author", saved.getUserId(), "作者为选择账号，非操作人");
        assertEquals("op_admin", saved.getReviewUser(), "审计：审核人记操作人");
        assertEquals("op_admin", saved.getCreateBy());
        assertEquals("OPERATOR", view.getSource());
        verify(banPolicy).requireCanPublish("u_author");
        verify(postStatRepository).ensure(anyString(), eq("u_author"), any());
        verify(topicRepository).increasePostCount("ct_1", 1);
        verify(notificationDispatcher).notifyAll(any(), eq("op_admin"),
                eq(NotificationType.MENTION), anyString(), anyString());
        verify(notificationDispatcher, never()).notify(anyString(), anyString(),
                eq(NotificationType.POST_REVIEW), anyString(), anyString());
    }

    @Test
    @DisplayName("运营发帖：作者账号不存在或 CIAM 降级均拒绝（104029，fail-closed）")
    void 运营发帖作者不存在() {
        when(authorResolver.resolve(any())).thenReturn(Map.of());
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_missing").operator("op_admin").content("公告").build()));
        assertEquals(CommErrorCode.COMM_AUTHOR_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).insert(any());
    }

    @Test
    @DisplayName("运营发帖：作者账号处于禁言/封禁中拒绝（不豁免）")
    void 运营发帖作者被封禁() {
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u_author", CommUserRef.builder().userId("u_author").build()));
        doThrow(new CommException(CommErrorCode.COMM_USER_BANNED, "禁言中"))
                .when(banPolicy).requireCanPublish("u_author");
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_author").operator("op_admin").content("公告").build()));
        assertEquals(CommErrorCode.COMM_USER_BANNED.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).insert(any());
    }

    @Test
    @DisplayName("运营发帖：正文图片与转发全空拒绝提交")
    void 运营发帖内容为空() {
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u_author", CommUserRef.builder().userId("u_author").build()));
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_author").operator("op_admin").build()));
        assertEquals(CommErrorCode.COMM_CONTENT_EMPTY.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("运营发帖：拦截级敏感词拒绝，转人工级打标直发")
    void 运营发帖敏感词() {
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u_author", CommUserRef.builder().userId("u_author").build()));
        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.BLOCK);
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_author").operator("op_admin").content("违规内容").build()));
        assertEquals(CommErrorCode.COMM_SENSITIVE_HIT.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).insert(any());

        when(sensitiveWordFilter.match(anyString())).thenReturn(SensitiveLevel.MANUAL);
        stubInsertCapture();
        stubDetailLookup(this::savedPost);
        postAppService.createByOperator(CommOperatorPostCmd.builder()
                .authorUserId("u_author").operator("op_admin").content("含广告文案").build());
        CommPost saved = savedPost().orElseThrow();
        assertEquals(PostStatus.PUBLISHED, saved.getStatus(), "转人工级仍直发");
        assertTrue(saved.getSensitiveHit(), "转人工级打标留待抽检");
    }

    @Test
    @DisplayName("运营发帖：群组不存在/已解散 104019、群已封禁 104024，且不校验成员")
    void 运营发帖挂群组() {
        when(authorResolver.resolve(any())).thenReturn(Map.of(
                "u_author", CommUserRef.builder().userId("u_author").build()));
        when(groupPolicy.requireViewable("g_missing"))
                .thenThrow(new CommException(CommErrorCode.COMM_GROUP_NOT_FOUND, "群组不存在"));
        CommException notFound = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_author").operator("op_admin")
                        .content("群公告").groupId("g_missing").build()));
        assertEquals(CommErrorCode.COMM_GROUP_NOT_FOUND.getCode(), notFound.getErrorCode().getCode());

        when(groupPolicy.requireViewable("g_banned")).thenReturn(
                CommGroup.builder().groupId("g_banned").status(GroupStatus.BANNED).build());
        doThrow(new CommException(CommErrorCode.COMM_GROUP_BANNED, "群组已封禁"))
                .when(groupPolicy).requireWritable(any());
        CommException banned = assertThrows(CommException.class,
                () -> postAppService.createByOperator(CommOperatorPostCmd.builder()
                        .authorUserId("u_author").operator("op_admin")
                        .content("群公告").groupId("g_banned").build()));
        assertEquals(CommErrorCode.COMM_GROUP_BANNED.getCode(), banned.getErrorCode().getCode());
        verify(groupPolicy, never()).requireCanPublishInGroup(any(), any());
        verify(groupPolicy, never()).requireMember(any(), any());
        verify(postRepository, never()).insert(any());
    }

    @Test
    @DisplayName("运营编辑：用户发布的帖子拒绝改写（104002）")
    void 运营编辑用户帖() {
        when(postRepository.findByPostId("cp_1"))
                .thenReturn(Optional.of(post("cp_1", "u1", PostStatus.PUBLISHED)));
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.updateByOperator(CommOperatorPostCmd.builder()
                        .postId("cp_1").authorUserId("u1").operator("op_admin").content("改写").build()));
        assertEquals(CommErrorCode.COMM_NO_PERMISSION.getCode(), exception.getErrorCode().getCode());
        verify(postRepository, never()).updatePublishedContent(any(), any());
    }

    @Test
    @DisplayName("运营编辑：非已发布状态拒绝（104016）")
    void 运营编辑非已发布() {
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(
                post("cp_1", "u_author", PostStatus.OFFLINE).toBuilder()
                        .source(PostSource.OPERATOR).build()));
        CommException exception = assertThrows(CommException.class,
                () -> postAppService.updateByOperator(CommOperatorPostCmd.builder()
                        .postId("cp_1").operator("op_admin").content("改写").build()));
        assertEquals(CommErrorCode.COMM_STATE_CONFLICT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("运营编辑：保持已发布且话题计数重算")
    void 运营编辑保持已发布() {
        CommPost operatorPost = post("cp_1", "u_author", PostStatus.PUBLISHED).toBuilder()
                .source(PostSource.OPERATOR).build();
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(operatorPost));
        when(postRepository.updatePublishedContent(any(), any())).thenReturn(1);
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        stubDetailLookup(() -> Optional.of(operatorPost));
        when(postTopicRepository.findTopicIdsByPostIds(any()))
                .thenReturn(Map.of("cp_1", List.of("ct_old")))
                .thenReturn(Map.of("cp_1", List.of("ct_new")));

        CommPostView view = postAppService.updateByOperator(CommOperatorPostCmd.builder()
                .postId("cp_1").operator("op_admin").content("公告改").build());

        ArgumentCaptor<CommPost> captor = ArgumentCaptor.forClass(CommPost.class);
        verify(postRepository).updatePublishedContent(captor.capture(), eq(List.of(PostStatus.PUBLISHED)));
        assertEquals("公告改", captor.getValue().getContent());
        assertEquals("op_admin", captor.getValue().getModifyBy());
        verify(topicRepository).increasePostCount("ct_old", -1);
        verify(topicRepository).increasePostCount("ct_new", 1);
        assertEquals("cp_1", view.getPostId());
    }

    @Test
    @DisplayName("用户发帖：来源默认 USER、仍为待审核")
    void 用户发帖来源为USER() {
        when(sensitiveWordFilter.match(anyString())).thenReturn(null);
        stubInsertCapture();
        stubDetailLookup(this::savedPost);
        postAppService.create(CommPostCmd.builder().operator("u1").content("用户帖").build());
        CommPost saved = savedPost().orElseThrow();
        assertEquals(PostSource.USER, saved.getSource());
        assertEquals(PostStatus.PENDING_REVIEW, saved.getStatus());
    }

    @Test
    @DisplayName("审核列表：来源筛选透传至查询对象")
    void 审核列表来源筛选() {
        when(postRepository.search(any())).thenReturn(new CommPage<>(List.of(), 0, 0, 10));
        postAppService.reviewList(PostStatus.PUBLISHED, PostSource.OPERATOR, null, null, null, 0, 10);
        ArgumentCaptor<CommPostQuery> captor = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(captor.capture());
        assertEquals(PostSource.OPERATOR, captor.getValue().getSource());
        assertEquals(PostStatus.PUBLISHED, captor.getValue().getStatus());
    }

    private final AtomicReference<CommPost> insertedPost = new AtomicReference<>();

    private void stubInsertCapture() {
        insertedPost.set(null);
        doAnswer(invocation -> {
            insertedPost.set(invocation.getArgument(0));
            return null;
        }).when(postRepository).insert(any());
    }

    private Optional<CommPost> savedPost() {
        return Optional.ofNullable(insertedPost.get());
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

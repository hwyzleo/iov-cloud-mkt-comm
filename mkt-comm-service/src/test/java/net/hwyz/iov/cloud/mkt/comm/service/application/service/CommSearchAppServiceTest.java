package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchResultView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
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

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 服务层聚合搜索应用服务单元测试（MKT-COMM-DSN-CR-008 §20.10）。
 * <p>
 * 覆盖：关键词校验（空/过短/超长 → 104011）、三域独立分页与 total、viewer 双向拉黑排除、
 * 无 viewer 不排除、话题 post_count 排序、群组非私密过滤与既有装配复用、作者/车系字段可空。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("服务层聚合搜索")
class CommSearchAppServiceTest {

    private static final Instant BASE_TIME = Instant.parse("2026-12-10T10:00:00Z");

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommTopicRepository topicRepository;
    @Mock
    private CommGroupAppService groupAppService;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommBlockedUserResolver blockedUserResolver;

    private CommSearchAppService searchAppService;

    @BeforeEach
    void setUp() {
        searchAppService = new CommSearchAppService(postRepository, topicRepository, groupAppService,
                postAppService, blockedUserResolver, new CommProperties());
        when(postRepository.search(any())).thenReturn(CommPage.<CommPost>builder()
                .items(List.of()).total(0).page(0).size(10).build());
        when(topicRepository.search(any())).thenReturn(CommPage.<CommTopic>builder()
                .items(List.of()).total(0).page(0).size(10).build());
        when(groupAppService.list(any(), any(), any(), any(), any())).thenReturn(
                CommPageView.<CommGroupView>builder()
                        .items(List.of()).total(0).page(0).size(10).build());
        when(blockedUserResolver.excludedUserIds(any())).thenReturn(List.of());
        when(postAppService.toViews(anyList(), isNull(), anyInt())).thenAnswer(invocation -> {
            List<CommPost> posts = invocation.getArgument(0);
            return posts.stream().map(post -> CommPostView.builder()
                    .postId(post.getPostId()).userId(post.getUserId())
                    .authorName("nick-" + post.getUserId()).content("正文")
                    .createdAt(post.getCreateTime()).build()).toList();
        });
    }

    @Test
    @DisplayName("关键词：空/过短/超长均拒绝（104011）且不查库")
    void 关键词校验() {
        assertInvalidArgument(() -> searchAppService.search(null, null, 0, 10, 0, 10, 0, 10));
        assertInvalidArgument(() -> searchAppService.search(null, "   ", 0, 10, 0, 10, 0, 10));
        assertInvalidArgument(() -> searchAppService.search(null, "a", 0, 10, 0, 10, 0, 10));
        assertInvalidArgument(() -> searchAppService.search(null, " a ", 0, 10, 0, 10, 0, 10));
        assertInvalidArgument(() -> searchAppService.search(null, "x".repeat(65),
                0, 10, 0, 10, 0, 10));
        verifyNoInteractions(postRepository, topicRepository, groupAppService);
    }

    @Test
    @DisplayName("关键词：trim 后 2 字符即通过，首尾空白被剔除后下传")
    void 关键词归一化() {
        searchAppService.search(null, "  星舰  ", 0, 10, 0, 10, 0, 10);
        ArgumentCaptor<CommPostQuery> postQuery = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(postQuery.capture());
        assertEquals("星舰", postQuery.getValue().getKeyword());
        ArgumentCaptor<CommTopicQuery> topicQuery = ArgumentCaptor.forClass(CommTopicQuery.class);
        verify(topicRepository).search(topicQuery.capture());
        assertEquals("星舰", topicQuery.getValue().getKeyword());
        verify(groupAppService).list(null, null, "星舰", 0, 10);
    }

    @Test
    @DisplayName("三域独立分页：各域 page/size 独立归一化，互不影响")
    void 三域独立分页() {
        CommSearchResultView result = searchAppService.search(null, "星舰", 1, 5, 2, 3, 0, 50);
        ArgumentCaptor<CommPostQuery> postQuery = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(postQuery.capture());
        assertEquals(1, postQuery.getValue().getPage());
        assertEquals(5, postQuery.getValue().getSize());
        ArgumentCaptor<CommTopicQuery> topicQuery = ArgumentCaptor.forClass(CommTopicQuery.class);
        verify(topicRepository).search(topicQuery.capture());
        assertEquals(2, topicQuery.getValue().getPage());
        assertEquals(3, topicQuery.getValue().getSize());
        verify(groupAppService).list(null, null, "星舰", 0, 50);
        assertNotNull(result);
        assertEquals(0, result.getPosts().getItems().size());
        assertEquals(0, result.getTopics().getItems().size());
        assertEquals(0, result.getGroups().getItems().size());
    }

    @Test
    @DisplayName("三域独立分页：size 越界（>50 或 <=0）拒绝 104011")
    void 分页越界() {
        assertInvalidArgument(() -> searchAppService.search(null, "星舰", 0, 51, 0, 10, 0, 10));
        assertInvalidArgument(() -> searchAppService.search(null, "星舰", 0, 10, 0, 0, 0, 10));
        assertInvalidArgument(() -> searchAppService.search(null, "星舰", -1, 10, 0, 10, 0, 10));
    }

    @Test
    @DisplayName("帖子域：仅已发布 + 关键词 + viewer 双向拉黑排除")
    void 帖子域拉黑排除() {
        when(blockedUserResolver.excludedUserIds("u2")).thenReturn(List.of("u9", "u8"));
        when(postRepository.search(any())).thenReturn(CommPage.<CommPost>builder()
                .items(List.of(post("cp_1", "u1")))
                .total(1).page(0).size(10).build());

        CommSearchResultView result = searchAppService.search("u2", "星舰", 0, 10, 0, 10, 0, 10);

        ArgumentCaptor<CommPostQuery> postQuery = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(postQuery.capture());
        assertEquals(PostStatus.PUBLISHED, postQuery.getValue().getStatus());
        assertTrue(postQuery.getValue().isLatestFirst(), "帖子域按发布时间倒序");
        assertEquals(List.of("u9", "u8"), List.copyOf(postQuery.getValue().getExcludeUserIds()));
        // 契约不暴露个性化字段：toViews 以 null viewer 调用（作者解析仍在同一漏斗内完成）
        verify(postAppService).toViews(anyList(), isNull(), eq(new CommProperties().getFeedImageLimit()));
        assertEquals(1, result.getPosts().getTotal());
        assertEquals("cp_1", result.getPosts().getItems().get(0).getPostId());
        assertEquals("nick-u1", result.getPosts().getItems().get(0).getAuthorName());
    }

    @Test
    @DisplayName("帖子域：无 viewer 不排除拉黑")
    void 无viewer不排除() {
        searchAppService.search(null, "星舰", 0, 10, 0, 10, 0, 10);
        ArgumentCaptor<CommPostQuery> postQuery = ArgumentCaptor.forClass(CommPostQuery.class);
        verify(postRepository).search(postQuery.capture());
        assertTrue(postQuery.getValue().getExcludeUserIds().isEmpty(), "无 viewer 时不排除任何用户");
        verify(blockedUserResolver).excludedUserIds(null);
    }

    @Test
    @DisplayName("话题域：仅正常状态 + 关键词 + post_count 倒序")
    void 话题域排序() {
        when(topicRepository.search(any())).thenReturn(CommPage.<CommTopic>builder()
                .items(List.of(CommTopic.builder().topicId("ct_1").name("星舰").postCount(7)
                        .status(TopicStatus.NORMAL).build()))
                .total(1).page(0).size(10).build());

        CommSearchResultView result = searchAppService.search(null, "星舰", 0, 10, 0, 10, 0, 10);

        ArgumentCaptor<CommTopicQuery> topicQuery = ArgumentCaptor.forClass(CommTopicQuery.class);
        verify(topicRepository).search(topicQuery.capture());
        assertEquals(TopicStatus.NORMAL, topicQuery.getValue().getStatus());
        assertTrue(topicQuery.getValue().isOrderByPostCount(), "服务层搜索按帖子数倒序");
        assertEquals(1, result.getTopics().getTotal());
        assertEquals("ct_1", result.getTopics().getItems().get(0).getTopicId());
        assertEquals(7, result.getTopics().getItems().get(0).getPostCount());
    }

    @Test
    @DisplayName("群组域：复用既有列表装配（正常且非私密 + 关键词），车系展示名可空")
    void 群组域装配() {
        when(groupAppService.list(null, null, "星舰", 0, 10)).thenReturn(
                CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder().groupId("g1").name("星舰 7 车友群")
                                .groupType("CAR_FRIEND").memberCount(12)
                                .vehicleSeriesId("CL_1").vehicleSeriesName(null).build()))
                        .total(1).page(0).size(10).build());

        CommSearchResultView result = searchAppService.search(null, "星舰", 0, 10, 0, 10, 0, 10);

        verify(groupAppService).list(null, null, "星舰", 0, 10);
        assertEquals(1, result.getGroups().getTotal());
        assertEquals("g1", result.getGroups().getItems().get(0).getGroupId());
        assertEquals(12, result.getGroups().getItems().get(0).getMemberCount());
        assertNull(result.getGroups().getItems().get(0).getVehicleSeriesName(), "车系展示名缺失置 null");
    }

    @Test
    @DisplayName("空结果：三域 total=0 且 items 为空列表（非 null）")
    void 空结果() {
        CommSearchResultView result = searchAppService.search(null, "不存在", 0, 10, 0, 10, 0, 10);
        assertEquals(0, result.getPosts().getTotal());
        assertEquals(0, result.getTopics().getTotal());
        assertEquals(0, result.getGroups().getTotal());
        assertTrue(result.getPosts().getItems().isEmpty());
        assertTrue(result.getTopics().getItems().isEmpty());
        assertTrue(result.getGroups().getItems().isEmpty());
    }

    @Test
    @DisplayName("帖子域：作者信息降级（CIAM 不可用）时条目不缺失、字段为 null")
    void 作者降级() {
        when(postRepository.search(any())).thenReturn(CommPage.<CommPost>builder()
                .items(List.of(post("cp_1", "u1"))).total(1).page(0).size(10).build());
        when(postAppService.toViews(anyList(), isNull(), anyInt())).thenAnswer(invocation -> {
            List<CommPost> posts = invocation.getArgument(0);
            return posts.stream().map(post -> CommPostView.builder()
                    .postId(post.getPostId()).userId(post.getUserId())
                    .authorName(null).authorAvatarUrl(null).build()).toList();
        });

        CommSearchResultView result = searchAppService.search(null, "星舰", 0, 10, 0, 10, 0, 10);

        assertEquals(1, result.getPosts().getItems().size());
        assertNull(result.getPosts().getItems().get(0).getAuthorName());
        assertNull(result.getPosts().getItems().get(0).getAuthorAvatarUrl());
    }

    private CommPost post(String postId, String userId) {
        return CommPost.builder().postId(postId).userId(userId).status(PostStatus.PUBLISHED)
                .createTime(BASE_TIME).build();
    }

    private void assertInvalidArgument(Runnable action) {
        CommException exception = assertThrows(CommException.class, action::run);
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }
}

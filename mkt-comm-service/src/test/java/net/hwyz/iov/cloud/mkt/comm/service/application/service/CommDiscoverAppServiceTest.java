package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCursorView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDiscoverFeedItemView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommStatView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommUserGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommFeedCursor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommFeedCursorCodec;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 探索页只读应用服务单元测试（MKT-COMM-DSN-CR-003：/feed 游标分页，/group 维持 offset）。
 * <p>
 * MKT-COMM-DSN-CR-004：作者昵称/头像批量装载（单页一次）、五态降级与分页结果不受影响。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("探索页只读服务")
class CommDiscoverAppServiceTest {

    private static final Instant BASE_TIME = Instant.parse("2026-12-07T10:00:00Z");

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommGroupAppService groupAppService;
    @Mock
    private CommUserGateway userGateway;

    private CommDiscoverAppService discoverAppService;

    private final CommFeedCursorCodec codec = new CommFeedCursorCodec();

    @BeforeEach
    void setUp() {
        discoverAppService = new CommDiscoverAppService(postRepository, postAppService,
                groupAppService, userGateway, new CommProperties());
        when(userGateway.findByUserIds(any())).thenReturn(Map.of());
        when(postRepository.searchKeyset(anyBoolean(), any(), anyInt())).thenReturn(List.of());
        when(postAppService.toViews(anyList(), isNull(), anyInt())).thenAnswer(invocation -> {
            List<CommPost> posts = invocation.getArgument(0);
            return posts.stream().map(post -> CommPostView.builder()
                    .postId(post.getPostId())
                    .userId(post.getUserId())
                    .createdAt(post.getCreateTime())
                    .stat(CommStatView.builder().viewCount(1).likeCount(2).commentCount(3).build())
                    .build()).toList();
        });
    }

    @Test
    @DisplayName("信息流：缺省 latest、首页无游标、多取一条探测 hasMore")
    void 最新首页() {
        when(postRepository.searchKeyset(false, null, 11)).thenReturn(List.of(post("cp_1", 1L)));
        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed(null, null, null);
        assertEquals(1, page.getItems().size());
        assertFalse(page.isHasMore());
        assertNull(page.getNextCursor());
        verify(postRepository).searchKeyset(false, null, 11);
    }

    @Test
    @DisplayName("信息流：latest 有更多时按最后一条 (createTime,id) 编码 nextCursor")
    void 最新翻页() {
        when(postRepository.searchKeyset(false, null, 3)).thenReturn(List.of(
                post("cp_1", 1L), post("cp_2", 2L), post("cp_3", 3L)));
        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("latest", null, 2);
        assertTrue(page.isHasMore());
        assertEquals(2, page.getItems().size());
        CommFeedCursor cursor = codec.decode(page.getNextCursor());
        assertEquals(CommFeedCursor.TYPE_LATEST, cursor.getType());
        assertEquals(2L, cursor.getId());
        assertEquals(BASE_TIME.plusSeconds(2), cursor.getCreateTime());
    }

    @Test
    @DisplayName("信息流：hot 游标透传热度分并校验游标类型")
    void 热门翻页() {
        String cursor = codec.encodeHot(9L, BASE_TIME, 5L);
        when(postRepository.searchKeyset(true, null, 3)).thenReturn(List.of(
                post("cp_1", 1L), post("cp_2", 2L)));
        discoverAppService.feed("hot", cursor, 2);
        ArgumentCaptor<CommFeedCursor> anchor = ArgumentCaptor.forClass(CommFeedCursor.class);
        verify(postRepository).searchKeyset(org.mockito.ArgumentMatchers.eq(true), anchor.capture(),
                org.mockito.ArgumentMatchers.eq(3));
        assertEquals(CommFeedCursor.TYPE_HOT, anchor.getValue().getType());
        assertEquals(9L, anchor.getValue().getScore());
        assertEquals(BASE_TIME, anchor.getValue().getCreateTime());
        assertEquals(5L, anchor.getValue().getId());

        when(postRepository.searchKeyset(true, null, 2)).thenReturn(List.of(
                post("cp_1", 1L), post("cp_2", 2L)));
        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("hot", null, 1);
        assertTrue(page.isHasMore());
        CommFeedCursor next = codec.decode(page.getNextCursor());
        assertEquals(CommFeedCursor.TYPE_HOT, next.getType());
        assertEquals(1L, next.getId());
        // 热度分 = 浏览 1 + 点赞 2 + 评论 3 * 2
        assertEquals(9L, next.getScore());
    }

    @Test
    @DisplayName("信息流：游标与 type 不匹配拒绝")
    void 游标类型不匹配() {
        String latestCursor = codec.encodeLatest(BASE_TIME, 5L);
        assertInvalidArgument(() -> discoverAppService.feed("hot", latestCursor, 10));
    }

    @Test
    @DisplayName("信息流：非法游标拒绝且不查库")
    void 非法游标() {
        assertInvalidArgument(() -> discoverAppService.feed("latest", "not-a-cursor", 10));
    }

    @Test
    @DisplayName("信息流：非法 type 拒绝")
    void 非法类型() {
        assertInvalidArgument(() -> discoverAppService.feed("recommend", null, 10));
    }

    @Test
    @DisplayName("信息流：limit 缺省 10、上限 50，越界拒绝")
    void 分页参数() {
        discoverAppService.feed(null, null, null);
        verify(postRepository).searchKeyset(false, null, 11);
        assertInvalidArgument(() -> discoverAppService.feed(null, null, 51));
        assertInvalidArgument(() -> discoverAppService.feed(null, null, 0));
        assertInvalidArgument(() -> discoverAppService.feed(null, null, -1));
    }

    @Test
    @DisplayName("群组：维持 offset 分页（正常且非私密）")
    void 群组() {
        when(groupAppService.list(null, "CAR_FRIEND", null, 0, 10)).thenReturn(
                CommPageView.<CommGroupView>builder()
                        .items(List.of(CommGroupView.builder().groupId("g1").build()))
                        .total(1).page(0).size(10).build());
        CommPageView<CommGroupView> page = discoverAppService.groups("CAR_FRIEND", 0, 10);
        assertEquals(1, page.getTotal());
        assertNotNull(page.getItems());
        verify(groupAppService).list(null, "CAR_FRIEND", null, 0, 10);
    }

    @Test
    @DisplayName("作者信息：同批重复作者只触发一次批量调用，命中即装配昵称/头像")
    void 作者批量一次() {
        when(postRepository.searchKeyset(false, null, 4)).thenReturn(List.of(
                post("cp_1", 1L, "u1"), post("cp_2", 2L, "u1"), post("cp_3", 3L, "u2")));
        when(userGateway.findByUserIds(any())).thenReturn(Map.of(
                "u1", CommUserRef.builder().userId("u1").nickname("阿耀").avatarUrl("https://oss/u1.png").build(),
                "u2", CommUserRef.builder().userId("u2").nickname("小星").avatarUrl("https://oss/u2.png").build()));

        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("latest", null, 3);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(userGateway, times(1)).findByUserIds(captor.capture());
        assertEquals(List.of("u1", "u2"), new ArrayList<>(captor.getValue()), "去重后单次批量查询");
        assertEquals("阿耀", page.getItems().get(0).getAuthorName());
        assertEquals("https://oss/u1.png", page.getItems().get(0).getAuthorAvatarUrl());
        assertEquals("u1", page.getItems().get(1).getPost().getUserId());
        assertEquals("小星", page.getItems().get(2).getAuthorName());
        assertFalse(page.isHasMore());
        assertNull(page.getNextCursor());
    }

    @Test
    @DisplayName("作者信息：部分命中与空白字段一律为 null，分页结果不受影响")
    void 作者部分命中() {
        when(postRepository.searchKeyset(false, null, 3)).thenReturn(List.of(
                post("cp_1", 1L, "u1"), post("cp_2", 2L, "u2")));
        when(userGateway.findByUserIds(any())).thenReturn(Map.of(
                "u1", CommUserRef.builder().userId("u1").nickname("  ").avatarUrl(null).build()));

        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("latest", null, 2);

        assertNull(page.getItems().get(0).getAuthorName(), "空白昵称不回退、不返回空串");
        assertNull(page.getItems().get(0).getAuthorAvatarUrl());
        assertNull(page.getItems().get(1).getAuthorName(), "未命中作者静默缺省");
        assertEquals("cp_2", page.getItems().get(1).getPost().getPostId());
        assertNull(page.getNextCursor());
    }

    @Test
    @DisplayName("作者信息：网关返回 null（CIAM 降级）仍返回正文，游标与 hasMore 不变")
    void 作者降级为空() {
        when(postRepository.searchKeyset(false, null, 2)).thenReturn(List.of(
                post("cp_1", 1L, "u1"), post("cp_2", 2L, "u1")));
        when(userGateway.findByUserIds(any())).thenReturn(null);

        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("latest", null, 1);

        assertEquals(1, page.getItems().size());
        assertEquals("cp_1", page.getItems().get(0).getPost().getPostId());
        assertNull(page.getItems().get(0).getAuthorName());
        assertTrue(page.isHasMore());
        CommFeedCursor next = codec.decode(page.getNextCursor());
        assertEquals(1L, next.getId());
    }

    @Test
    @DisplayName("作者信息：网关抛异常（fallback 未生效）不使 /feed 失败")
    void 作者异常降级() {
        when(postRepository.searchKeyset(true, null, 2)).thenReturn(List.of(post("cp_1", 1L, "u1")));
        when(userGateway.findByUserIds(any())).thenThrow(new IllegalStateException("CIAM down"));

        CommCursorView<CommDiscoverFeedItemView> page = discoverAppService.feed("hot", null, 1);

        assertEquals(1, page.getItems().size());
        assertNull(page.getItems().get(0).getAuthorName());
        assertNull(page.getItems().get(0).getAuthorAvatarUrl());
        assertFalse(page.isHasMore());
    }

    @Test
    @DisplayName("作者信息：空页或无 userId 时不发起批量调用")
    void 作者空页不调网关() {
        discoverAppService.feed("latest", null, 10);
        verify(userGateway, never()).findByUserIds(any());

        when(postRepository.searchKeyset(false, null, 2)).thenReturn(List.of(
                post("cp_1", 1L), post("cp_2", 2L)));
        discoverAppService.feed("latest", null, 1);
        verify(userGateway, never()).findByUserIds(any());
    }

    private CommPost post(String postId, long id) {
        return CommPost.builder().postId(postId).id(id).status(PostStatus.PUBLISHED)
                .createTime(BASE_TIME.plusSeconds(id)).build();
    }

    private CommPost post(String postId, long id, String userId) {
        return CommPost.builder().postId(postId).id(id).userId(userId).status(PostStatus.PUBLISHED)
                .createTime(BASE_TIME.plusSeconds(id)).build();
    }

    private void assertInvalidArgument(Runnable action) {
        CommException exception = assertThrows(CommException.class, action::run);
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }
}

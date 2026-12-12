package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 社区信息流 / 搜索应用服务单元测试（MKT-COMM-DSN-CR-009：搜索用户域补齐昵称头像与关注状态）。
 * <p>
 * 覆盖：用户域与帖子域各自一次批量（不跨域合并）、关注状态三态、未登录不做关注判定、
 * 空结果短路、CIAM 降级不中断列表。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("社区信息流与搜索")
class CommFeedAppServiceTest {

    private static final String KEYWORD = "星舰";

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommTopicRepository topicRepository;
    @Mock
    private CommBlockedUserResolver blockedUserResolver;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommAuthorResolver authorResolver;
    @Mock
    private CommFollowRepository followRepository;

    private CommFeedAppService feedAppService;

    @BeforeEach
    void setUp() {
        feedAppService = new CommFeedAppService(postRepository, topicRepository, blockedUserResolver,
                postAppService, authorResolver, followRepository, new CommProperties());
        when(blockedUserResolver.excludedUserIds(any())).thenReturn(List.of());
        when(postRepository.search(any())).thenReturn(postsPage());
        when(postAppService.toViews(anyList(), any(), anyInt()))
                .thenReturn(List.of(CommPostView.builder().postId("p1").userId("u9").build()));
    }

    @Test
    @DisplayName("搜索用户域：昵称头像一次批量、关注状态按查看者关系判定")
    void 搜索用户域装配() {
        when(postRepository.searchUserIds(eq(KEYWORD), eq(0), eq(10))).thenReturn(idsPage("u2", "u3"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of("u2", ref("u2")));
        when(followRepository.findFollowedUserIds(eq("v1"), anyList())).thenReturn(Set.of("u3"));

        CommSearchView view = feedAppService.search("v1", KEYWORD, 0, 10);

        assertEquals(1, view.getPosts().getTotal(), "帖子域不受影响");
        assertEquals(2, view.getUsers().getTotal());
        CommUserRefView first = view.getUsers().getItems().get(0);
        assertEquals("u2", first.getUserId());
        assertEquals("nick-u2", first.getNickname());
        assertEquals("https://oss/u2.png", first.getAvatarUrl());
        assertFalse(first.isFollowed(), "未关注用户 followed=false");
        CommUserRefView second = view.getUsers().getItems().get(1);
        assertEquals("u3", second.getUserId());
        assertNull(second.getNickname(), "CIAM 未命中静默缺省且不回退 userId");
        assertTrue(second.isFollowed(), "已关注用户 followed=true");
        // 用户域仅一次作者批量、一次关注批量（帖子域由 toViews 漏斗承担，不跨域合并）
        verify(authorResolver, times(1)).resolve(anyList());
        verify(followRepository, times(1)).findFollowedUserIds(eq("v1"), anyList());
        verify(postAppService, times(1)).toViews(anyList(), any(), anyInt());
    }

    @Test
    @DisplayName("搜索未登录：昵称头像正常、followed 全 false 且不做关注判定")
    void 搜索未登录() {
        when(postRepository.searchUserIds(eq(KEYWORD), eq(0), eq(10))).thenReturn(idsPage("u2"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of("u2", ref("u2")));

        CommSearchView view = feedAppService.search(null, KEYWORD, 0, 10);

        assertEquals("nick-u2", view.getUsers().getItems().get(0).getNickname());
        assertFalse(view.getUsers().getItems().get(0).isFollowed());
        verify(followRepository, never()).findFollowedUserIds(any(), anyList());
    }

    @Test
    @DisplayName("搜索用户域空结果：不做关注判定、分页元数据保留")
    void 搜索用户域空结果() {
        when(postRepository.searchUserIds(eq(KEYWORD), eq(0), eq(10))).thenReturn(emptyIdsPage());
        when(authorResolver.resolve(anyList())).thenReturn(Map.of());

        CommSearchView view = feedAppService.search("v1", KEYWORD, 0, 10);

        assertEquals(0, view.getUsers().getTotal());
        assertTrue(view.getUsers().getItems().isEmpty());
        verify(followRepository, never()).findFollowedUserIds(any(), anyList());
    }

    @Test
    @DisplayName("搜索用户域 CIAM 降级：昵称头像 null，列表不中断")
    void 搜索用户域降级() {
        when(postRepository.searchUserIds(eq(KEYWORD), eq(0), eq(10))).thenReturn(idsPage("u2"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of());
        when(followRepository.findFollowedUserIds(eq("v1"), anyList())).thenReturn(Set.of());

        CommSearchView view = feedAppService.search("v1", KEYWORD, 0, 10);

        assertEquals(1, view.getUsers().getItems().size());
        assertNull(view.getUsers().getItems().get(0).getNickname());
        assertNull(view.getUsers().getItems().get(0).getAvatarUrl());
        assertFalse(view.getUsers().getItems().get(0).isFollowed());
    }

    private CommPage<CommPost> postsPage() {
        return CommPage.<CommPost>builder().items(List.of()).total(1).page(0).size(10).build();
    }

    private CommPage<String> idsPage(String... userIds) {
        return CommPage.<String>builder().items(List.of(userIds)).total(userIds.length)
                .page(0).size(10).build();
    }

    private CommPage<String> emptyIdsPage() {
        return CommPage.<String>builder().items(List.of()).total(0).page(0).size(10).build();
    }

    private CommUserRef ref(String userId) {
        return CommUserRef.builder().userId(userId).nickname("nick-" + userId)
                .avatarUrl("https://oss/" + userId + ".png").build();
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPrivacyCmd;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFavoriteRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserPrivacyRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 个人主页与隐私设置单元测试（US-011 / US-012）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("个人主页与隐私")
class CommProfileAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommFollowRepository followRepository;
    @Mock
    private CommBlockRepository blockRepository;
    @Mock
    private CommFavoriteRepository favoriteRepository;
    @Mock
    private CommUserPrivacyRepository userPrivacyRepository;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommAuthorResolver authorResolver;

    private CommProfileAppService profileAppService;

    @BeforeEach
    void setUp() {
        profileAppService = new CommProfileAppService(postRepository, followRepository, blockRepository,
                favoriteRepository, userPrivacyRepository, postAppService, authorResolver,
                new CommProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("主页仅自己可见时他人访问被拒绝")
    void 私密主页() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.PRIVATE)
                .favoriteVisibility(FavoriteVisibility.PRIVATE).build()));
        CommException exception = assertThrows(CommException.class,
                () -> profileAppService.profile("u2", "u1"));
        assertEquals(CommErrorCode.COMM_NO_PERMISSION.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("主页仅关注者可见时已关注者可访问")
    void 关注者可见() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.FOLLOWER)
                .favoriteVisibility(FavoriteVisibility.PUBLIC).build()));
        when(followRepository.exists("u2", "u1")).thenReturn(true);
        when(followRepository.countFollower("u1")).thenReturn(3L);
        when(followRepository.countFollowee("u1")).thenReturn(5L);
        when(postRepository.countByUser("u1", net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus.PUBLISHED))
                .thenReturn(2L);
        when(favoriteRepository.countVisibleByUser("u1")).thenReturn(3L);
        var view = profileAppService.profile("u2", "u1");
        assertEquals("u1", view.getUserId());
        assertEquals(2L, view.getPostCount());
        assertEquals(3L, view.getFollowerCount());
        assertTrue(view.isFollowed());
    }

    @Test
    @DisplayName("收藏仅自己可见时他人访问被拒绝")
    void 私密收藏() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.PUBLIC)
                .favoriteVisibility(FavoriteVisibility.PRIVATE).build()));
        CommException exception = assertThrows(CommException.class,
                () -> profileAppService.favorites("u2", "u1", 0, 10));
        assertEquals(CommErrorCode.COMM_NO_PERMISSION.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("更新隐私设置写入 upsert")
    void 更新隐私() {
        var view = profileAppService.updatePrivacy(CommPrivacyCmd.builder()
                .profileVisibility(ProfileVisibility.FOLLOWER)
                .favoriteVisibility(FavoriteVisibility.PRIVATE)
                .operator("u1").build());
        assertEquals("FOLLOWER", view.getProfileVisibility());
        assertEquals("PRIVATE", view.getFavoriteVisibility());
        verify(userPrivacyRepository).upsert(any(CommUserPrivacy.class));
    }

    @Test
    @DisplayName("未登录查询隐私设置被拒绝")
    void 未登录() {
        CommException exception = assertThrows(CommException.class, () -> profileAppService.privacy(null));
        assertEquals(CommErrorCode.COMM_UNAUTHENTICATED.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("自己看自己返回可见收藏数（我的页四项统计）")
    void 本人收藏数() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.PRIVATE)
                .favoriteVisibility(FavoriteVisibility.PRIVATE).build()));
        when(favoriteRepository.countVisibleByUser("u1")).thenReturn(7L);
        when(postRepository.countByUser("u1",
                net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus.PUBLISHED)).thenReturn(2L);
        when(followRepository.countFollower("u1")).thenReturn(3L);
        when(followRepository.countFollowee("u1")).thenReturn(5L);
        var view = profileAppService.profile("u1", "u1");
        assertEquals(7L, view.getFavoriteCount());
        assertEquals(2L, view.getPostCount());
        assertEquals(3L, view.getFollowerCount());
        assertEquals(5L, view.getFolloweeCount());
    }

    @Test
    @DisplayName("他人收藏不可见时数量返回 0 且不泄露真实值")
    void 他人私密收藏数() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.PUBLIC)
                .favoriteVisibility(FavoriteVisibility.PRIVATE).build()));
        when(favoriteRepository.countVisibleByUser("u1")).thenReturn(7L);
        assertEquals(0L, profileAppService.profile("u2", "u1").getFavoriteCount());
        verify(favoriteRepository, org.mockito.Mockito.never()).countVisibleByUser("u1");
    }

    @Test
    @DisplayName("收藏公开时他人可见数量")
    void 公开收藏数() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.PUBLIC)
                .favoriteVisibility(FavoriteVisibility.PUBLIC).build()));
        when(favoriteRepository.countVisibleByUser("u1")).thenReturn(4L);
        assertEquals(4L, profileAppService.profile("u2", "u1").getFavoriteCount());
    }

    @Test
    @DisplayName("隐私缺省为公开")
    void 缺省公开() {
        when(userPrivacyRepository.findByUserId(any())).thenReturn(Optional.empty());
        when(followRepository.countFollower("u1")).thenReturn(0L);
        when(followRepository.countFollowee("u1")).thenReturn(0L);
        assertEquals("PUBLIC", profileAppService.profile("u2", "u1").getProfileVisibility());
    }

    @Test
    @DisplayName("粉丝列表装配昵称头像与关注状态（单请求各一次批量）")
    void 粉丝列表装配() {
        stubPublicProfile("u1");
        when(followRepository.searchFollowerIds("u1", 0, 10)).thenReturn(idsPage("u2", "u3", "u4"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of(
                "u2", ref("u2"), "u3", ref("u3")));
        when(followRepository.findFollowedUserIds(eq("v1"), anyList())).thenReturn(Set.of("u2"));

        CommPageView<CommUserRefView> page = profileAppService.followers("v1", "u1", 0, 10);

        assertEquals(3, page.getTotal());
        assertEquals(3, page.getItems().size());
        CommUserRefView hit = page.getItems().get(0);
        assertEquals("u2", hit.getUserId());
        assertEquals("nick-u2", hit.getNickname());
        assertEquals("https://oss/u2.png", hit.getAvatarUrl());
        assertTrue(hit.isFollowed(), "已关注用户在粉丝列表中 followed=true");
        assertFalse(page.getItems().get(1).isFollowed(), "未关注用户 followed=false");
        assertNull(page.getItems().get(2).getNickname(), "CIAM 未命中静默缺省且不回退 userId");
        assertNull(page.getItems().get(2).getAvatarUrl());
        assertFalse(page.getItems().get(2).isFollowed());
        verify(authorResolver, times(1)).resolve(anyList());
        verify(followRepository, times(1)).findFollowedUserIds(eq("v1"), anyList());
    }

    @Test
    @DisplayName("关注列表本人视角 followed 全为 true（批量判定天然成立）")
    void 关注列表本人视角() {
        stubPublicProfile("u1");
        when(followRepository.searchFolloweeIds("u1", 0, 10)).thenReturn(idsPage("u2", "u3"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of(
                "u2", ref("u2"), "u3", ref("u3")));
        when(followRepository.findFollowedUserIds(eq("u1"), anyList())).thenReturn(Set.of("u2", "u3"));

        CommPageView<CommUserRefView> page = profileAppService.following("u1", "u1", 0, 10);

        assertEquals(2, page.getItems().size());
        page.getItems().forEach(item -> assertTrue(item.isFollowed(), "本人关注列表 followed 恒 true"));
        assertEquals("nick-u2", page.getItems().get(0).getNickname());
        assertEquals("https://oss/u2.png", page.getItems().get(0).getAvatarUrl());
    }

    @Test
    @DisplayName("关注列表他人视角 followed 按查看者真实关系判定（不恒 true）")
    void 关注列表他人视角() {
        stubPublicProfile("u1");
        when(followRepository.searchFolloweeIds("u1", 0, 10)).thenReturn(idsPage("u2", "u3"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of());
        when(followRepository.findFollowedUserIds(eq("v1"), anyList())).thenReturn(Set.of("u3"));

        CommPageView<CommUserRefView> page = profileAppService.following("v1", "u1", 0, 10);

        assertFalse(page.getItems().get(0).isFollowed(), "查看者未关注 u2");
        assertTrue(page.getItems().get(1).isFollowed(), "查看者已关注 u3");
    }

    @Test
    @DisplayName("未登录：昵称头像正常、followed 全 false 且不做关注判定")
    void 未登录粉丝列表() {
        stubPublicProfile("u1");
        when(followRepository.searchFollowerIds("u1", 0, 10)).thenReturn(idsPage("u2"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of("u2", ref("u2")));

        CommPageView<CommUserRefView> page = profileAppService.followers("", "u1", 0, 10);

        assertEquals("nick-u2", page.getItems().get(0).getNickname());
        assertFalse(page.getItems().get(0).isFollowed());
        verify(followRepository, never()).findFollowedUserIds(any(), anyList());
    }

    @Test
    @DisplayName("CIAM 降级/空命中：昵称头像 null，列表不中断且关注状态照常")
    void 粉丝列表作者降级() {
        stubPublicProfile("u1");
        when(followRepository.searchFollowerIds("u1", 0, 10)).thenReturn(idsPage("u2"));
        when(authorResolver.resolve(anyList())).thenReturn(Map.of());
        when(followRepository.findFollowedUserIds(eq("v1"), anyList())).thenReturn(Set.of("u2"));

        CommPageView<CommUserRefView> page = profileAppService.followers("v1", "u1", 0, 10);

        assertEquals(1, page.getItems().size());
        assertNull(page.getItems().get(0).getNickname());
        assertNull(page.getItems().get(0).getAvatarUrl());
        assertTrue(page.getItems().get(0).isFollowed());
        assertEquals(1, page.getTotal());
    }

    @Test
    @DisplayName("他人视角主页装配昵称头像（单请求一次，不查无关用户）")
    void 他人视角主页昵称头像() {
        stubPublicProfile("u1");
        stubProfileCounts("u1", 2L, 3L, 5L, 4L);
        when(authorResolver.resolve(List.of("u1"))).thenReturn(Map.of("u1", ref("u1")));

        var view = profileAppService.profile("v1", "u1");

        assertEquals("nick-u1", view.getNickname());
        assertEquals("https://oss/u1.png", view.getAvatarUrl());
        assertEquals(2L, view.getPostCount());
        assertEquals(3L, view.getFollowerCount());
        assertEquals(5L, view.getFolloweeCount());
        assertEquals(4L, view.getFavoriteCount());
        assertEquals("PUBLIC", view.getProfileVisibility());
        assertFalse(view.isSelf());
        verify(authorResolver, times(1)).resolve(List.of("u1"));
    }

    @Test
    @DisplayName("本人视角主页同样装配昵称头像")
    void 本人视角主页昵称头像() {
        stubPublicProfile("u1");
        stubProfileCounts("u1", 2L, 3L, 5L, 7L);
        when(authorResolver.resolve(List.of("u1"))).thenReturn(Map.of("u1", ref("u1")));

        var view = profileAppService.profile("u1", "u1");

        assertEquals("nick-u1", view.getNickname());
        assertEquals("https://oss/u1.png", view.getAvatarUrl());
        assertTrue(view.isSelf());
        verify(authorResolver, times(1)).resolve(List.of("u1"));
    }

    @Test
    @DisplayName("未登录查看主页也能拿到昵称头像")
    void 未登录主页昵称头像() {
        stubPublicProfile("u1");
        stubProfileCounts("u1", 2L, 3L, 5L, 0L);
        when(authorResolver.resolve(List.of("u1"))).thenReturn(Map.of("u1", ref("u1")));

        var view = profileAppService.profile(null, "u1");

        assertEquals("nick-u1", view.getNickname());
        assertEquals("https://oss/u1.png", view.getAvatarUrl());
        assertFalse(view.isSelf());
        assertFalse(view.isFollowed());
        verify(authorResolver, times(1)).resolve(List.of("u1"));
    }

    @Test
    @DisplayName("CIAM 降级/空命中：昵称头像 null，计数/关系/可见性照常且不中断")
    void 主页作者降级() {
        stubPublicProfile("u1");
        when(followRepository.exists("v1", "u1")).thenReturn(true);
        stubProfileCounts("u1", 2L, 3L, 5L, 4L);
        when(authorResolver.resolve(anyList())).thenReturn(Map.of());

        var view = profileAppService.profile("v1", "u1");

        assertNull(view.getNickname(), "CIAM 未命中不回退 userId");
        assertNull(view.getAvatarUrl());
        assertEquals(2L, view.getPostCount());
        assertEquals(3L, view.getFollowerCount());
        assertEquals(5L, view.getFolloweeCount());
        assertEquals(4L, view.getFavoriteCount());
        assertEquals("PUBLIC", view.getProfileVisibility());
        assertEquals("PUBLIC", view.getFavoriteVisibility());
        assertTrue(view.isFollowed());
    }

    @Test
    @DisplayName("昵称/头像空白归一为 null（不回退 userId、不返回空串）")
    void 主页昵称空白归一() {
        stubPublicProfile("u1");
        stubProfileCounts("u1", 0L, 0L, 0L, 0L);
        when(authorResolver.resolve(List.of("u1"))).thenReturn(Map.of("u1", CommUserRef.builder()
                .userId("u1").nickname("   ").avatarUrl("").build()));

        var view = profileAppService.profile("v1", "u1");

        assertNull(view.getNickname());
        assertNull(view.getAvatarUrl());
    }

    @Test
    @DisplayName("主页不可见时直接拒绝且不发起 CIAM 解析")
    void 不可见主页不解析作者() {
        when(userPrivacyRepository.findByUserId("u1")).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId("u1").profileVisibility(ProfileVisibility.PRIVATE)
                .favoriteVisibility(FavoriteVisibility.PRIVATE).build()));

        assertThrows(CommException.class, () -> profileAppService.profile("u2", "u1"));

        verify(authorResolver, never()).resolve(anyList());
    }

    private void stubProfileCounts(String userId, long postCount, long followerCount, long followeeCount,
                                   long favoriteCount) {
        when(postRepository.countByUser(userId,
                net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus.PUBLISHED)).thenReturn(postCount);
        when(followRepository.countFollower(userId)).thenReturn(followerCount);
        when(followRepository.countFollowee(userId)).thenReturn(followeeCount);
        when(favoriteRepository.countVisibleByUser(userId)).thenReturn(favoriteCount);
    }

    private void stubPublicProfile(String userId) {
        when(userPrivacyRepository.findByUserId(userId)).thenReturn(Optional.of(CommUserPrivacy.builder()
                .userId(userId).profileVisibility(ProfileVisibility.PUBLIC)
                .favoriteVisibility(FavoriteVisibility.PUBLIC).build()));
    }

    private CommPage<String> idsPage(String... userIds) {
        return CommPage.<String>builder().items(List.of(userIds)).total(userIds.length)
                .page(0).size(10).build();
    }

    private CommUserRef ref(String userId) {
        return CommUserRef.builder().userId(userId).nickname("nick-" + userId)
                .avatarUrl("https://oss/" + userId + ".png").build();
    }
}

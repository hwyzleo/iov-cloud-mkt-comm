package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPrivacyCmd;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private CommUserPrivacyRepository userPrivacyRepository;
    @Mock
    private CommPostAppService postAppService;

    private CommProfileAppService profileAppService;

    @BeforeEach
    void setUp() {
        profileAppService = new CommProfileAppService(postRepository, followRepository, blockRepository,
                userPrivacyRepository, postAppService, new CommProperties(),
                Clock.fixed(NOW, ZoneOffset.UTC));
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
    @DisplayName("隐私缺省为公开")
    void 缺省公开() {
        when(userPrivacyRepository.findByUserId(any())).thenReturn(Optional.empty());
        when(followRepository.countFollower("u1")).thenReturn(0L);
        when(followRepository.countFollowee("u1")).thenReturn(0L);
        assertEquals("PUBLIC", profileAppService.profile("u2", "u1").getProfileVisibility());
    }
}

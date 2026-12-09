package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFollowCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFavoriteCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTargetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommLikeView;
import net.hwyz.iov.cloud.mkt.comm.service.support.InteractionFixtures;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommFollowView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFavoriteRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 互动应用服务单元测试（US-005 / US-006 / US-007 / US-016）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("互动应用服务")
class CommInteractionAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommCommentRepository commentRepository;
    @Mock
    private CommPostStatRepository postStatRepository;
    @Mock
    private CommLikeRepository likeRepository;
    @Mock
    private CommFavoriteRepository favoriteRepository;
    @Mock
    private CommFollowRepository followRepository;
    @Mock
    private CommBlockRepository blockRepository;
    @Mock
    private CommBanPolicy banPolicy;
    @Mock
    private CommNotificationDispatcher notificationDispatcher;

    private InteractionFixtures.ActivityGatewayStub activityGateway;

    private InteractionFixtures.InMemoryCounter activityCounter;

    private CommInteractionAppService interactionAppService;

    @BeforeEach
    void setUp() {
        activityGateway = new InteractionFixtures.ActivityGatewayStub();
        activityCounter = new InteractionFixtures.InMemoryCounter();
        interactionAppService = new CommInteractionAppService(postRepository, commentRepository,
                postStatRepository, likeRepository, favoriteRepository, followRepository, blockRepository,
                banPolicy, notificationDispatcher,
                InteractionFixtures.registry(postRepository, postStatRepository,
                        org.mockito.Mockito.mock(net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy.class),
                        activityGateway, activityCounter, false),
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(CommPost.builder()
                .postId("cp_1").userId("u1").status(PostStatus.PUBLISHED).build()));
        when(postStatRepository.findByPostIds(any())).thenReturn(Map.of("cp_1",
                CommPostStat.builder().postId("cp_1").likeCount(1L).favoriteCount(1L).build()));
    }

    @Test
    @DisplayName("重复点赞幂等：唯一约束命中不重复计数")
    void 幂等点赞() {
        when(likeRepository.insertIgnore(anyString(), eq("u2"), eq(TargetType.POST), eq("cp_1"),
                eq("u2"), any())).thenReturn(true, false);
        interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.POST).targetId("cp_1").operator("u2").build());
        interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.POST).targetId("cp_1").operator("u2").build());
        verify(postStatRepository, org.mockito.Mockito.times(1))
                .increaseLike(eq("cp_1"), eq(1), eq("u2"), any());
        verify(notificationDispatcher, org.mockito.Mockito.times(1))
                .notify(eq("u1"), eq("u2"), eq(NotificationType.LIKE), eq("cp_1"), anyString());
    }

    @Test
    @DisplayName("存在拉黑关系时拒绝点赞")
    void 拉黑阻断点赞() {
        when(blockRepository.existsEither("u2", "u1")).thenReturn(true);
        CommException exception = assertThrows(CommException.class,
                () -> interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.POST).targetId("cp_1").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_BLOCKED.getCode(), exception.getErrorCode().getCode());
        verify(likeRepository, never()).insertIgnore(anyString(), anyString(), any(), anyString(),
                anyString(), any());
    }


    @Test
    @DisplayName("活动点赞：计数分派到活动统计，无作者不发通知")
    void 活动点赞() {
        when(likeRepository.insertIgnore(anyString(), eq("u2"), eq(TargetType.ACTIVITY), eq("ca_1"),
                eq("u2"), any())).thenReturn(true);
        CommLikeView view = interactionAppService.like(CommTargetCmd.builder()
                .targetType(TargetType.ACTIVITY).targetId("ca_1").operator("u2").build());
        assertTrue(view.isLiked());
        assertEquals(1L, activityCounter.likeCount("ca_1"));
        verify(postStatRepository, never()).increaseLike(anyString(), anyInt(), anyString(), any());
        verify(notificationDispatcher, never()).notify(anyString(), anyString(), any(), anyString(),
                anyString());
    }

    @Test
    @DisplayName("活动未开启点赞返回不可互动")
    void 活动未开启点赞() {
        activityGateway.withTarget(
                net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget
                        .of(net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType.ACTIVITY,
                                "ca_1", null, true, false));
        CommException exception = assertThrows(CommException.class,
                () -> interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_1").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(),
                exception.getErrorCode().getCode());
        verify(likeRepository, never()).insertIgnore(anyString(), anyString(), any(), anyString(),
                anyString(), any());
    }

    @Test
    @DisplayName("活动目标不存在返回目标不存在")
    void 活动目标不存在() {
        activityGateway.withFailure(new CommException(CommErrorCode.COMM_TARGET_NOT_FOUND, "不存在"));
        CommException exception = assertThrows(CommException.class,
                () -> interactionAppService.like(CommTargetCmd.builder()
                        .targetType(TargetType.ACTIVITY).targetId("ca_1").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("取消点赞不校验目标：活动下线后仍可清理点赞")
    void 取消点赞不校验目标() {
        activityGateway.withFailure(new CommException(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE, "已下线"));
        when(likeRepository.delete("u2", TargetType.ACTIVITY, "ca_1")).thenReturn(1);
        CommLikeView view = interactionAppService.unlike("u2", TargetType.ACTIVITY, "ca_1");
        assertTrue(!view.isLiked());
        assertEquals(-1L, activityCounter.likeCount("ca_1"));
    }

    @Test
    @DisplayName("不能关注自己")
    void 关注自己() {
        CommException exception = assertThrows(CommException.class,
                () -> interactionAppService.follow(CommFollowCmd.builder()
                        .targetUserId("u2").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_SELF_OPERATION_NOT_ALLOWED.getCode(),
                exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("关注成功通知被关注人并回写粉丝数")
    void 关注通知() {
        when(followRepository.insertIgnore(anyString(), eq("u2"), eq("u1"), eq("u2"), any())).thenReturn(true);
        when(followRepository.countFollower("u1")).thenReturn(1L);
        CommFollowView view = interactionAppService.follow(CommFollowCmd.builder()
                .targetUserId("u1").operator("u2").build());
        assertEquals(1L, view.getFollowerCount());
        verify(notificationDispatcher).notify(eq("u1"), eq("u2"), eq(NotificationType.FOLLOW),
                eq("u2"), anyString());
    }

    @Test
    @DisplayName("重复收藏幂等不重复计数")
    void 幂等收藏() {
        when(favoriteRepository.insertIgnore(anyString(), eq("u2"), eq("cp_1"), eq("u2"), any()))
                .thenReturn(false);
        interactionAppService.favorite(CommFavoriteCmd.builder().postId("cp_1").operator("u2").build());
        verify(postStatRepository, never()).increaseFavorite(anyString(), anyInt(), anyString(), any());
    }
}

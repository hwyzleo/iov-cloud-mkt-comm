package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionCountView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionStatView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionRegistry;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import net.hwyz.iov.cloud.mkt.comm.service.support.InteractionFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * 互动计数只读服务单元测试（MKT-COMM-DSN-CR-007 §19.5.1 / §19.5.2）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("互动计数服务")
class CommInteractionStatAppServiceTest {

    @Mock
    private CommLikeRepository likeRepository;

    private InteractionFixtures.ActivityGatewayStub activityGateway;

    private InteractionFixtures.InMemoryCounter activityCounter;

    private CommInteractionStatAppService appService;

    @BeforeEach
    void setUp() {
        activityGateway = new InteractionFixtures.ActivityGatewayStub();
        activityCounter = new InteractionFixtures.InMemoryCounter();
        InteractionRegistry registry = InteractionFixtures.registry(
                org.mockito.Mockito.mock(
                        net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository.class),
                org.mockito.Mockito.mock(
                        net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository.class),
                org.mockito.Mockito.mock(
                        net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy.class),
                activityGateway, activityCounter, false);
        appService = new CommInteractionStatAppService(registry, likeRepository, new CommProperties());
    }

    @Test
    @DisplayName("空集合短路返回空列表")
    void 空集合短路() {
        assertTrue(appService.counts("ACTIVITY", List.of()).isEmpty());
        assertTrue(appService.counts("ACTIVITY", null).isEmpty());
    }

    @Test
    @DisplayName("去重保序、缺失目标按 0 返回")
    void 去重与缺失() {
        activityCounter.increaseLike("ca_1", 3, "u1", Instant.now());
        activityCounter.increaseComment("ca_1", 2, "u1", Instant.now());
        List<CommInteractionCountView> views = appService.counts("ACTIVITY",
                List.of("ca_1", "ca_2", "ca_1"));
        assertEquals(2, views.size());
        assertEquals("ca_1", views.get(0).getBizId());
        assertEquals(3L, views.get(0).getLikeCount());
        assertEquals(2L, views.get(0).getCommentCount());
        assertEquals(0L, views.get(1).getLikeCount());
        assertEquals(0L, views.get(1).getCommentCount());
    }

    @Test
    @DisplayName("批量超限返回参数错误")
    void 批量超限() {
        CommProperties properties = new CommProperties();
        properties.getInteraction().setCountBatchLimit(1);
        CommInteractionStatAppService limited = new CommInteractionStatAppService(
                InteractionFixtures.registry(
                        org.mockito.Mockito.mock(
                                net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository.class),
                        org.mockito.Mockito.mock(
                                net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository.class),
                        org.mockito.Mockito.mock(
                                net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy.class),
                        activityGateway, activityCounter, false),
                likeRepository, properties);
        CommException exception = assertThrows(CommException.class,
                () -> limited.counts("ACTIVITY", List.of("ca_1", "ca_2")));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("目标类型非法返回参数错误")
    void 目标类型非法() {
        CommException exception = assertThrows(CommException.class,
                () -> appService.counts("UNKNOWN", List.of("ca_1")));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("单目标计数：点赞状态 + 缓存快照，缺失快照时开关为 null")
    void 单目标计数() {
        activityCounter.increaseLike("ca_1", 1, "u2", Instant.now());
        when(likeRepository.exists("u2", net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType.ACTIVITY,
                "ca_1")).thenReturn(true);
        CommInteractionStatView view = appService.stat("u2", BizType.ACTIVITY, "ca_1");
        assertEquals(1L, view.getLikeCount());
        assertTrue(view.isLiked());
        assertEquals(Boolean.TRUE, view.getCommentable());

        activityGateway.withTarget(null);
        CommInteractionStatView unknown = appService.stat(null, BizType.ACTIVITY, "ca_9");
        assertEquals(0L, unknown.getLikeCount());
        assertNull(unknown.getCommentable());
        assertNull(unknown.getLikeable());
        assertTrue(!unknown.isLiked());
    }

    @Test
    @DisplayName("活动目标快照映射：评论/点赞开关按快照返回")
    void 快照开关() {
        activityGateway.withTarget(InteractionTarget.of(BizType.ACTIVITY, "ca_1", null, false, true));
        CommInteractionStatView view = appService.stat(null, BizType.ACTIVITY, "ca_1");
        assertEquals(Boolean.FALSE, view.getCommentable());
        assertEquals(Boolean.TRUE, view.getLikeable());
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionAction;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 活动互动目标网关单元测试（MKT-COMM-DSN-CR-007 §19.5：目标校验矩阵与 fail-closed）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("活动互动目标网关")
class ActivityInteractionTargetGatewayTest {

    @Mock
    private CmsActivityTargetClient client;

    private ActivityInteractionTargetGateway gateway;

    @BeforeEach
    void setUp() {
        CommProperties properties = new CommProperties();
        properties.getInteraction().setActivityTargetCacheTtlSeconds(10);
        gateway = new ActivityInteractionTargetGateway(client, new ActivityTargetCache(properties));
    }

    private CmsActivityTargetResponse response(boolean exists, boolean interactable,
                                               boolean commentable, boolean likeable) {
        return CmsActivityTargetResponse.builder()
                .activityId("ca_1").exists(exists).interactable(interactable)
                .commentable(commentable).likeable(likeable).build();
    }

    @Test
    @DisplayName("存在且可互动：返回无作者目标并缓存")
    void 正常目标() {
        when(client.getTarget("ca_1")).thenReturn(response(true, true, true, true));
        InteractionTarget target = gateway.validate("ca_1", "u2", InteractionAction.COMMENT);
        assertTrue(target.isCommentable());
        assertTrue(target.isLikeable());
        assertTrue(!target.ownerPresent());
        assertNull(gateway.ownerId("ca_1"));
        // 第二次窗口内命中缓存，不再调用 mkt-cms
        gateway.validate("ca_1", "u3", InteractionAction.LIKE);
        verify(client, times(1)).getTarget("ca_1");
    }

    @Test
    @DisplayName("活动不存在 → 104030")
    void 活动不存在() {
        when(client.getTarget("ca_1")).thenReturn(response(false, false, false, false));
        CommException exception = assertThrows(CommException.class,
                () -> gateway.validate("ca_1", "u2", InteractionAction.COMMENT));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("空响应 → 104030")
    void 空响应() {
        when(client.getTarget("ca_1")).thenReturn(null);
        CommException exception = assertThrows(CommException.class,
                () -> gateway.validate("ca_1", "u2", InteractionAction.LIKE));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_FOUND.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("已下线/未开始/已结束 → 104031")
    void 不可互动() {
        when(client.getTarget("ca_1")).thenReturn(response(true, false, true, true));
        CommException exception = assertThrows(CommException.class,
                () -> gateway.validate("ca_1", "u2", InteractionAction.LIKE));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("评论开关关闭只拦评论，点赞仍可")
    void 评论开关() {
        when(client.getTarget("ca_1")).thenReturn(response(true, true, false, true));
        CommException exception = assertThrows(CommException.class,
                () -> gateway.validate("ca_1", "u2", InteractionAction.COMMENT));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(), exception.getErrorCode().getCode());
        assertEquals(true, gateway.validate("ca_1", "u2", InteractionAction.LIKE).isLikeable());
    }

    @Test
    @DisplayName("点赞开关关闭只拦点赞，评论仍可")
    void 点赞开关() {
        when(client.getTarget("ca_1")).thenReturn(response(true, true, true, false));
        assertEquals(true, gateway.validate("ca_1", "u2", InteractionAction.COMMENT).isCommentable());
        CommException exception = assertThrows(CommException.class,
                () -> gateway.validate("ca_1", "u2", InteractionAction.LIKE));
        assertEquals(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("上游异常 → 104017（fail-closed），且不缓存")
    void 上游异常() {
        when(client.getTarget("ca_1")).thenThrow(new IllegalStateException("timeout"));
        CommException exception = assertThrows(CommException.class,
                () -> gateway.validate("ca_1", "u2", InteractionAction.COMMENT));
        assertEquals(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE.getCode(),
                exception.getErrorCode().getCode());
        verify(client, times(1)).getTarget("ca_1");
        assertTrue(gateway.snapshot("ca_1").isEmpty());
    }

    @Test
    @DisplayName("读路径不调用上游：requireReadable 空操作、snapshot 只读缓存")
    void 读路径不调用上游() {
        gateway.requireReadable("ca_1");
        assertTrue(gateway.snapshot("ca_1").isEmpty());
        verify(client, never()).getTarget("ca_1");
    }
}

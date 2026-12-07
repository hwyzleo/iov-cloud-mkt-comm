package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestMapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 手机端路由前缀契约测试。
 * <p>
 * 平台约定：手机端接口统一为 {@code /api/mobile/{域}/v1[/{资源}]}（参考 mkt-mall、mkt-cms、edd-umr）；
 * 本服务域为 {@code comm}，禁止使用无 /api/mobile 前缀的自定义根路径。
 *
 * @author hwyz_leo
 */
@DisplayName("手机端路由前缀契约")
class MobileCommRouteContractTest {

    private static final String PREFIX = "/api/mobile/comm/v1";

    @Test
    @DisplayName("全部手机端控制器以 /api/mobile/comm/v1 为前缀")
    void 前缀统一() {
        assertBase(MobileCommPostController.class, PREFIX);
        assertBase(MobileCommGroupController.class, PREFIX);
        assertBase(MobileCommCommentController.class, PREFIX + "/comment");
        assertBase(MobileCommInteractionController.class, PREFIX);
        assertBase(MobileCommFeedController.class, PREFIX);
        assertBase(MobileCommUserController.class, PREFIX);
        assertBase(MobileCommNotificationController.class, PREFIX + "/notification");
        assertBase(MobileCommAssetController.class, PREFIX + "/image");
    }

    private void assertBase(Class<?> controller, String expected) {
        RequestMapping mapping = controller.getAnnotation(RequestMapping.class);
        assertEquals(1, mapping.value().length, controller.getSimpleName());
        assertEquals(expected, mapping.value()[0], controller.getSimpleName());
        assertTrue(mapping.value()[0].startsWith("/api/mobile/"), controller.getSimpleName());
    }
}

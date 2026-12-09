package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * mkt-cms 活动互动目标只读客户端（写路径前置校验，唯一新增跨服务依赖边）。
 * <p>
 * 服务名取 Nacos 注册名 {@code mkt-cms}（与 {@code spring.application.name} 一致），
 * 与本服务 {@code mkt-comm} 的命名口径保持一致；不依赖服务发现之外的配置。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5：服务间接口不走 {@code ApiResponse} 信封；
 * 不依赖 mkt-cms-api 制品（避免跨仓库版本耦合），响应类型在 comm 侧本地声明。
 * <p>
 * 契约路径 {@code GET /api/service/content/v1/activity-interaction-targets/{activityId}}
 * （MKT-CMS-REQ/DSN-CR-008 评审结论：跨服务接口统一挂在 CMS 既有服务命名空间）。
 * <p>
 * 说明：未使用 FallbackFactory —— 本服务未全局开启 Feign 降级（见 application.yml 注释），
 * 上游异常由 {@code ActivityInteractionTargetGateway} 的 try/catch 统一映射为 104017（fail-closed）。
 *
 * @author hwyz_leo
 */
@FeignClient(name = "mkt-cms", contextId = "commCmsActivityTargetClient",
        path = "/api/service/content/v1")
public interface CmsActivityTargetClient {

    /**
     * 查询活动互动目标状态
     *
     * @param activityId 活动标识
     * @return 活动互动目标状态
     */
    @GetMapping("/activity-interaction-targets/{activityId}")
    CmsActivityTargetResponse getTarget(@PathVariable("activityId") String activityId);
}

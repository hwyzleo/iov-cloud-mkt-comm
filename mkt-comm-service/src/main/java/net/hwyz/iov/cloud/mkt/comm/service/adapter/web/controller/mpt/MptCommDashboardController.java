package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDashboardView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommDashboardAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端数据看板 API（US-026）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/dashboard")
public class MptCommDashboardController {

    private final CommDashboardAppService dashboardAppService;

    /**
     * 看板统计（区间总量 + 趋势）
     *
     * @param granularity 聚合粒度：DAY / WEEK / MONTH
     * @param days        回溯天数（默认 30，最大 365）
     * @return 看板视图
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping
    public ApiResponse<CommDashboardView> dashboard(
            @RequestParam(value = "granularity", required = false) String granularity,
            @RequestParam(value = "days", required = false) Integer days) {
        return ApiResponse.ok(dashboardAppService.dashboard(granularity, days));
    }
}

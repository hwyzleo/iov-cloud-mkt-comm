package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommHandleReportRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommReportView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommReportAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端举报处理 API（US-021）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/report")
public class MptCommReportController {

    private final CommReportAppService reportAppService;

    /**
     * 举报列表（物理分页）
     *
     * @param status     状态（可空）
     * @param targetType 目标类型（可空）
     * @param page       页码
     * @param size       页大小
     * @return 举报分页
     */
    @RequiresPermissions("mkt:comm:report")
    @GetMapping("/list")
    public ApiResponse<CommPageView<CommReportView>> list(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "targetType", required = false) String targetType,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(reportAppService.list(
                CommGuard.parseEnum(status, ReportStatus.class, null, "status"),
                CommGuard.parseEnum(targetType, TargetType.class, null, "targetType"),
                page, size));
    }

    /**
     * 处理举报（下架内容 / 忽略）
     *
     * @param reportId 举报标识
     * @param request  处理请求
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:report")
    @PostMapping("/{reportId}/handle")
    public ApiResponse<Void> handle(@PathVariable("reportId") String reportId,
                                    @RequestBody @Valid CommHandleReportRequest request) {
        reportAppService.handle(CommWebAssembler.toHandleCmd(
                reportId, request, OperatorResolver.currentOperator()));
        return ApiResponse.ok();
    }
}

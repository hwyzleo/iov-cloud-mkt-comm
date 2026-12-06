package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommNotificationReadRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommNotificationView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommNotificationAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端站内通知 API（US-017）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1/notification")
public class MobileCommNotificationController {

    private final CommNotificationAppService notificationAppService;

    /**
     * 通知列表（物理分页）
     *
     * @param unreadOnly 仅未读
     * @param page       页码
     * @param size       页大小
     * @return 通知分页
     */
    @GetMapping
    public ApiResponse<CommPageView<CommNotificationView>> list(
            @RequestParam(value = "unreadOnly", required = false) Boolean unreadOnly,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(notificationAppService.list(
                SecurityContextHolder.getUserId(), unreadOnly, page, size));
    }

    /**
     * 未读通知数
     *
     * @return 未读数
     */
    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount() {
        return ApiResponse.ok(notificationAppService.unreadCount(SecurityContextHolder.getUserId()));
    }

    /**
     * 标记已读（按标识 / 全部）
     *
     * @param request 已读请求
     * @return 影响行数
     */
    @PostMapping("/read")
    public ApiResponse<Integer> markRead(@RequestBody @Valid CommNotificationReadRequest request) {
        return ApiResponse.ok(notificationAppService.markRead(
                CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId())));
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommBanRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBanView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommUserBanAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端用户管理 API（US-023）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/user")
public class MptCommUserController {

    private final CommUserBanAppService userBanAppService;

    /**
     * 处置记录列表（物理分页）
     *
     * @param userId 用户标识（可空）
     * @param status 状态（可空）
     * @param page   页码
     * @param size   页大小
     * @return 处置分页
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/ban/list")
    public ApiResponse<CommPageView<CommBanView>> banList(
            @RequestParam(value = "userId", required = false) String userId,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(userBanAppService.list(userId,
                CommGuard.parseEnum(status, BanStatus.class, null, "status"), page, size));
    }

    /**
     * 禁言 / 封禁用户
     *
     * @param userId  用户标识
     * @param request 处置请求
     * @return 处置视图
     */
    @RequiresPermissions("mkt:comm:user")
    @PostMapping("/{userId}/ban")
    public ApiResponse<CommBanView> ban(@PathVariable("userId") String userId,
                                        @RequestBody @Valid CommBanRequest request) {
        return ApiResponse.ok(userBanAppService.ban(CommWebAssembler.toCmd(
                userId, request, OperatorResolver.currentOperator())));
    }

    /**
     * 解除处置
     *
     * @param userId 用户标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:user")
    @PostMapping("/{userId}/unban")
    public ApiResponse<Void> unban(@PathVariable("userId") String userId) {
        userBanAppService.unban(userId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }
}

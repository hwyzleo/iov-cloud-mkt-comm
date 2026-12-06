package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommSensitiveWordRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSensitiveWordView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommSensitiveWordAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端敏感词库管理 API（US-025）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/sensitive-word")
public class MptCommSensitiveWordController {

    private final CommSensitiveWordAppService sensitiveWordAppService;

    /**
     * 敏感词列表（物理分页）
     *
     * @param keyword 关键词（可空）
     * @param level   等级（可空）
     * @param status  状态（可空）
     * @param page    页码
     * @param size    页大小
     * @return 敏感词分页
     */
    @RequiresPermissions("mkt:comm:sensitive")
    @GetMapping
    public ApiResponse<CommPageView<CommSensitiveWordView>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "level", required = false) String level,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(sensitiveWordAppService.list(keyword,
                CommGuard.parseEnum(level, SensitiveLevel.class, null, "level"),
                CommGuard.parseEnum(status, EnabledStatus.class, null, "status"),
                page, size));
    }

    /**
     * 新增敏感词
     *
     * @param request 敏感词请求
     * @return 敏感词视图
     */
    @RequiresPermissions("mkt:comm:sensitive")
    @PostMapping
    public ApiResponse<CommSensitiveWordView> create(@RequestBody @Valid CommSensitiveWordRequest request) {
        return ApiResponse.ok(sensitiveWordAppService.create(
                CommWebAssembler.toCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 编辑敏感词
     *
     * @param word    敏感词
     * @param request 敏感词请求
     * @return 敏感词视图
     */
    @RequiresPermissions("mkt:comm:sensitive")
    @PutMapping("/{word}")
    public ApiResponse<CommSensitiveWordView> update(@PathVariable("word") String word,
                                                     @RequestBody @Valid CommSensitiveWordRequest request) {
        return ApiResponse.ok(sensitiveWordAppService.update(
                CommWebAssembler.toUpdateCmd(word, request, OperatorResolver.currentOperator())));
    }

    /**
     * 删除敏感词
     *
     * @param word 敏感词
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:sensitive")
    @DeleteMapping("/{word}")
    public ApiResponse<Void> delete(@PathVariable("word") String word) {
        sensitiveWordAppService.delete(word, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }
}

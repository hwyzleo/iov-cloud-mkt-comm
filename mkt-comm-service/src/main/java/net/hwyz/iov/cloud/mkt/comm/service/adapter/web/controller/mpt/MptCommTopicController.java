package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommTopicCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommTopicTopRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommTopicUpdateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommTopicAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端话题管理 API（US-024）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/topic")
public class MptCommTopicController {

    private final CommTopicAppService topicAppService;

    /**
     * 话题列表（物理分页）
     *
     * @param keyword 名称关键词（可空）
     * @param status  状态（可空）
     * @param page    页码
     * @param size    页大小
     * @return 话题分页
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/list")
    public ApiResponse<CommPageView<CommTopicView>> list(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(topicAppService.list(keyword,
                CommGuard.parseEnum(status, TopicStatus.class, null, "status"), page, size));
    }

    /**
     * 创建话题
     *
     * @param request 创建请求
     * @return 话题视图
     */
    @RequiresPermissions("mkt:comm:topic")
    @PostMapping
    public ApiResponse<CommTopicView> create(@RequestBody @Valid CommTopicCreateRequest request) {
        return ApiResponse.ok(topicAppService.create(
                CommWebAssembler.toCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 编辑话题
     *
     * @param topicId 话题标识
     * @param request 编辑请求
     * @return 话题视图
     */
    @RequiresPermissions("mkt:comm:topic")
    @PutMapping("/{topicId}")
    public ApiResponse<CommTopicView> update(@PathVariable("topicId") String topicId,
                                             @RequestBody @Valid CommTopicUpdateRequest request) {
        return ApiResponse.ok(topicAppService.update(
                CommWebAssembler.toCmd(topicId, request, OperatorResolver.currentOperator())));
    }

    /**
     * 置顶 / 取消置顶
     *
     * @param topicId 话题标识
     * @param request 置顶请求
     * @return 话题视图
     */
    @RequiresPermissions("mkt:comm:topic")
    @PostMapping("/{topicId}/top")
    public ApiResponse<CommTopicView> top(@PathVariable("topicId") String topicId,
                                          @RequestBody @Valid CommTopicTopRequest request) {
        return ApiResponse.ok(topicAppService.top(topicId, request.getTop(),
                OperatorResolver.currentOperator()));
    }

    /**
     * 封禁话题
     *
     * @param topicId 话题标识
     * @return 话题视图
     */
    @RequiresPermissions("mkt:comm:topic")
    @PostMapping("/{topicId}/ban")
    public ApiResponse<CommTopicView> ban(@PathVariable("topicId") String topicId) {
        return ApiResponse.ok(topicAppService.ban(topicId, OperatorResolver.currentOperator()));
    }
}

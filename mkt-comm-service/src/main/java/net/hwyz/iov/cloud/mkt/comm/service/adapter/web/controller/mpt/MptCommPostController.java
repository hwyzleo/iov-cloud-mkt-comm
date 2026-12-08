package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommBatchReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommOperatorPostRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * 社区运营端帖子管理 API（US-019 / US-022）。
 * <p>
 * 权限点：mkt:comm:query 查询与详情，mkt:comm:review 审核，mkt:comm:manage 下架/恢复/强删。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/post")
public class MptCommPostController {

    private final CommPostAppService postAppService;

    /**
     * 帖子审核列表（物理分页，可按状态/来源/时间筛选）
     *
     * @param status    状态（可空）
     * @param source    内容来源（可空=不限，USER/OPERATOR）
     * @param keyword   正文关键词（可空）
     * @param startTime 起始时间（可空）
     * @param endTime   结束时间（可空）
     * @param page      页码
     * @param size      页大小
     * @return 帖子分页
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/review/list")
    public ApiResponse<CommPageView<CommPostView>> reviewList(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "source", required = false) String source,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "startTime", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(value = "endTime", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(postAppService.reviewList(
                CommGuard.parseEnum(status, PostStatus.class, null, "status"),
                CommGuard.parseEnum(source, PostSource.class, null, "source"),
                keyword, startTime, endTime, page, size));
    }

    /**
     * 运营后台发帖（US-037：免审直发，作者为真实社区账号）
     *
     * @param request 发帖请求
     * @return 帖子视图
     */
    @RequiresPermissions("mkt:comm:publish")
    @PostMapping
    public ApiResponse<CommPostView> create(@RequestBody @Valid CommOperatorPostRequest request) {
        return ApiResponse.ok(postAppService.createByOperator(
                CommWebAssembler.toOperatorCreateCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 运营后台编辑帖子（仅运营来源、仅正文与图片，保持已发布）
     *
     * @param postId  帖子标识
     * @param request 编辑请求
     * @return 帖子视图
     */
    @RequiresPermissions("mkt:comm:publish")
    @PutMapping("/{postId}")
    public ApiResponse<CommPostView> update(@PathVariable("postId") String postId,
                                            @RequestBody @Valid CommOperatorPostRequest request) {
        return ApiResponse.ok(postAppService.updateByOperator(CommWebAssembler.toOperatorUpdateCmd(
                postId, request, OperatorResolver.currentOperator())));
    }

    /**
     * 审核帖子（通过 / 拒绝）
     *
     * @param postId  帖子标识
     * @param request 审核请求
     * @return 帖子视图
     */
    @RequiresPermissions("mkt:comm:review")
    @PostMapping("/{postId}/review")
    public ApiResponse<CommPostView> review(@PathVariable("postId") String postId,
                                            @RequestBody @Valid CommReviewRequest request) {
        return ApiResponse.ok(postAppService.review(CommWebAssembler.toCmd(
                postId, request, OperatorResolver.currentOperator())));
    }

    /**
     * 批量审核（逐条结果汇总，已处理项计入失败）
     *
     * @param request 批量审核请求
     * @return 批量结果
     */
    @RequiresPermissions("mkt:comm:review")
    @PostMapping("/review/batch")
    public ApiResponse<CommBatchReviewView> batchReview(@RequestBody @Valid CommBatchReviewRequest request) {
        return ApiResponse.ok(postAppService.batchReview(
                CommWebAssembler.toCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 帖子详情（含全部图片）
     *
     * @param postId 帖子标识
     * @return 帖子详情
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/{postId}")
    public ApiResponse<CommPostDetailView> detail(@PathVariable("postId") String postId) {
        return ApiResponse.ok(postAppService.mptDetail(postId));
    }

    /**
     * 下架帖子
     *
     * @param postId 帖子标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:manage")
    @PostMapping("/{postId}/offline")
    public ApiResponse<Void> offline(@PathVariable("postId") String postId) {
        postAppService.offline(postId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 恢复帖子
     *
     * @param postId 帖子标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:manage")
    @PostMapping("/{postId}/restore")
    public ApiResponse<Void> restore(@PathVariable("postId") String postId) {
        postAppService.restore(postId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 强制删除帖子
     *
     * @param postId 帖子标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:manage")
    @PostMapping("/{postId}/force-delete")
    public ApiResponse<Void> forceDelete(@PathVariable("postId") String postId) {
        postAppService.forceDelete(postId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }
}

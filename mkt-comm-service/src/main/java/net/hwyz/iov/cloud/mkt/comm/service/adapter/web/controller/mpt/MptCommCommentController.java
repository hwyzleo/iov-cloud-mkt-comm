package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommCommentBatchReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBatchReviewView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端评论管理 API（US-020 / US-022）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/comment")
public class MptCommCommentController {

    private final CommCommentAppService commentAppService;

    /**
     * 评论审核列表（物理分页）
     *
     * @param status  状态（可空）
     * @param keyword 关键词（可空）
     * @param page    页码
     * @param size    页大小
     * @return 评论分页
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/review/list")
    public ApiResponse<CommPageView<CommCommentView>> reviewList(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "bizType", required = false) String bizType,
            @RequestParam(value = "bizId", required = false) String bizId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(commentAppService.reviewList(
                CommGuard.parseEnum(status, CommentStatus.class, null, "status"),
                CommGuard.parseEnum(bizType, BizType.class, null, "bizType"),
                bizId, keyword, page, size));
    }

    /**
     * 评论批量审核（MKT-COMM-DSN-CR-007 §19.5.3）
     * <p>
     * 逐条独立处理，单条失败计入失败明细并继续，不整体回滚。
     *
     * @param request 批量审核请求
     * @return 批量结果
     */
    @RequiresPermissions("mkt:comm:review")
    @PostMapping("/review/batch")
    public ApiResponse<CommBatchReviewView> batchReview(
            @RequestBody @Valid CommCommentBatchReviewRequest request) {
        return ApiResponse.ok(commentAppService.reviewBatch(
                CommWebAssembler.toCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 审核评论（通过展示 / 拒绝隐藏）
     *
     * @param commentId 评论标识
     * @param request   审核请求
     * @return 评论视图
     */
    @RequiresPermissions("mkt:comm:review")
    @PostMapping("/{commentId}/review")
    public ApiResponse<CommCommentView> review(@PathVariable("commentId") String commentId,
                                               @RequestBody @Valid CommReviewRequest request) {
        return ApiResponse.ok(commentAppService.review(CommWebAssembler.toCmd(
                commentId, request, OperatorResolver.currentOperator())));
    }

    /**
     * 下架评论
     *
     * @param commentId 评论标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:manage")
    @PostMapping("/{commentId}/offline")
    public ApiResponse<Void> offline(@PathVariable("commentId") String commentId) {
        commentAppService.offline(commentId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 恢复评论
     *
     * @param commentId 评论标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:manage")
    @PostMapping("/{commentId}/restore")
    public ApiResponse<Void> restore(@PathVariable("commentId") String commentId) {
        commentAppService.restore(commentId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 强制删除评论
     *
     * @param commentId 评论标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:manage")
    @PostMapping("/{commentId}/force-delete")
    public ApiResponse<Void> forceDelete(@PathVariable("commentId") String commentId) {
        commentAppService.forceDelete(commentId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommCommentCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端评论 API（US-004）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1/comment")
public class MobileCommCommentController {

    private final CommCommentAppService commentAppService;

    /**
     * 评论 / 楼中楼回复
     *
     * @param request 评论请求
     * @return 评论视图
     */
    @PostMapping
    public ApiResponse<CommCommentView> create(@RequestBody @Valid CommCommentCreateRequest request) {
        return ApiResponse.ok(commentAppService.create(
                CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId())));
    }

    /**
     * 删除自己的评论
     *
     * @param commentId 评论标识
     * @return 空响应
     */
    @DeleteMapping("/{commentId}")
    public ApiResponse<Void> delete(@PathVariable("commentId") String commentId) {
        commentAppService.delete(SecurityContextHolder.getUserId(), commentId);
        return ApiResponse.ok();
    }

    /**
     * 按互动目标查询一级评论（物理分页，MKT-COMM-DSN-CR-007 §19.5.2）
     * <p>
     * 读路径不调用 mkt-cms；本人可见自己的待审评论（status=PENDING）。
     *
     * @param bizType 目标类型（缺省 POST）
     * @param bizId   目标标识
     * @param page    页码（从 0 开始）
     * @param size    页大小
     * @return 评论分页
     */
    @GetMapping("/list")
    public ApiResponse<CommPageView<CommCommentView>> list(
            @RequestParam(value = "bizType", required = false) String bizType,
            @RequestParam("bizId") String bizId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(commentAppService.listByTarget(
                SecurityContextHolder.getUserId(),
                CommGuard.parseEnum(bizType, BizType.class, BizType.POST, "bizType"),
                bizId, page, size));
    }

    /**
     * 楼中楼回复列表（物理分页）
     *
     * @param rootId 根评论标识
     * @param page   页码（从 0 开始）
     * @param size   页大小
     * @return 回复分页
     */
    @GetMapping("/{rootId}/replies")
    public ApiResponse<CommPageView<CommCommentView>> replies(@PathVariable("rootId") String rootId,
                                                             @RequestParam(value = "page", required = false) Integer page,
                                                             @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(commentAppService.replies(
                SecurityContextHolder.getUserId(), rootId, page, size));
    }
}

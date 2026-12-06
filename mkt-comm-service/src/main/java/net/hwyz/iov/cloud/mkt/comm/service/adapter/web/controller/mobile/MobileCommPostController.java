package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPostCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPostUpdateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostDetailView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端帖子 API（US-001 / US-002 / US-008）。
 * <p>
 * 发帖/编辑/删除/转发要求登录；详情允许未登录浏览已发布帖子。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1")
public class MobileCommPostController {

    private final CommPostAppService postAppService;

    /**
     * 发帖（进入待审核）
     *
     * @param request 发帖请求
     * @return 帖子视图
     */
    @PostMapping("/post")
    public ApiResponse<CommPostView> create(@RequestBody @Valid CommPostCreateRequest request) {
        return ApiResponse.ok(postAppService.create(
                CommWebAssembler.toCreateCmd(request, SecurityContextHolder.getUserId())));
    }

    /**
     * 编辑帖子（重新进入待审核）
     *
     * @param postId  帖子标识
     * @param request 编辑请求
     * @return 帖子视图
     */
    @PutMapping("/post/{postId}")
    public ApiResponse<CommPostView> update(@PathVariable("postId") String postId,
                                            @RequestBody @Valid CommPostUpdateRequest request) {
        return ApiResponse.ok(postAppService.update(
                CommWebAssembler.toUpdateCmd(postId, request, SecurityContextHolder.getUserId())));
    }

    /**
     * 删除帖子（作者）
     *
     * @param postId 帖子标识
     * @return 空响应
     */
    @DeleteMapping("/post/{postId}")
    public ApiResponse<Void> delete(@PathVariable("postId") String postId) {
        postAppService.delete(SecurityContextHolder.getUserId(), postId);
        return ApiResponse.ok();
    }

    /**
     * 帖子详情（全部图片 + 评论分页）
     *
     * @param postId 帖子标识
     * @return 帖子详情
     */
    @GetMapping("/post/{postId}")
    public ApiResponse<CommPostDetailView> detail(@PathVariable("postId") String postId) {
        return ApiResponse.ok(postAppService.detail(SecurityContextHolder.getUserId(), postId));
    }

    /**
     * 转发帖子（US-008：创建引用原帖的动态，进入审核）
     *
     * @param postId  被转发帖子标识
     * @param request 转发附言（可空）
     * @return 转发帖视图
     */
    @PostMapping("/post/{postId}/repost")
    public ApiResponse<CommPostView> repost(@PathVariable("postId") String postId,
                                            @RequestBody(required = false) CommPostCreateRequest request) {
        CommPostCreateRequest body = request == null ? new CommPostCreateRequest() : request;
        return ApiResponse.ok(postAppService.repost(
                CommWebAssembler.toRepostCmd(postId, body, SecurityContextHolder.getUserId())));
    }
}

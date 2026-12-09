package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommFavoriteRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommFollowRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommLikeRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommReportCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommFavoriteView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommFollowView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionStatView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommLikeView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommInteractionAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommInteractionStatAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommReportAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端互动 API（点赞 / 关注 / 收藏 / 拉黑 / 举报）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1")
public class MobileCommInteractionController {

    private final CommInteractionAppService interactionAppService;
    private final CommReportAppService reportAppService;
    private final CommInteractionStatAppService interactionStatAppService;

    /**
     * 点赞（幂等）
     *
     * @param request 点赞请求
     * @return 点赞状态
     */
    @PostMapping("/like")
    public ApiResponse<CommLikeView> like(@RequestBody @Valid CommLikeRequest request) {
        return ApiResponse.ok(interactionAppService.like(
                CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId())));
    }

    /**
     * 互动目标计数与互动状态（MKT-COMM-DSN-CR-007 §19.5.2）
     *
     * @param bizType 目标类型（缺省 POST）
     * @param bizId   目标标识
     * @return 计数视图
     */
    @GetMapping("/interaction/stat")
    public ApiResponse<CommInteractionStatView> stat(
            @RequestParam(value = "bizType", required = false) String bizType,
            @RequestParam("bizId") String bizId) {
        return ApiResponse.ok(interactionStatAppService.stat(
                SecurityContextHolder.getUserId(),
                CommGuard.parseEnum(bizType, BizType.class, BizType.POST, "bizType"),
                bizId));
    }

    /**
     * 取消点赞（幂等）
     *
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @return 点赞状态
     */
    @DeleteMapping("/like")
    public ApiResponse<CommLikeView> unlike(@RequestParam("targetType") String targetType,
                                            @RequestParam("targetId") String targetId) {
        return ApiResponse.ok(interactionAppService.unlike(SecurityContextHolder.getUserId(),
                CommGuard.parseEnum(targetType, TargetType.class, null, "targetType"), targetId));
    }

    /**
     * 收藏（幂等）
     *
     * @param request 收藏请求
     * @return 收藏状态
     */
    @PostMapping("/favorite")
    public ApiResponse<CommFavoriteView> favorite(@RequestBody @Valid CommFavoriteRequest request) {
        return ApiResponse.ok(interactionAppService.favorite(
                CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId())));
    }

    /**
     * 取消收藏（幂等）
     *
     * @param postId 帖子标识
     * @return 收藏状态
     */
    @DeleteMapping("/favorite")
    public ApiResponse<CommFavoriteView> unfavorite(@RequestParam("postId") String postId) {
        return ApiResponse.ok(interactionAppService.unfavorite(
                SecurityContextHolder.getUserId(), postId));
    }

    /**
     * 关注（幂等）
     *
     * @param request 关注请求
     * @return 关注状态
     */
    @PostMapping("/follow")
    public ApiResponse<CommFollowView> follow(@RequestBody @Valid CommFollowRequest request) {
        return ApiResponse.ok(interactionAppService.follow(
                CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId())));
    }

    /**
     * 取消关注（幂等）
     *
     * @param targetUserId 被关注人
     * @return 关注状态
     */
    @DeleteMapping("/follow")
    public ApiResponse<CommFollowView> unfollow(@RequestParam("targetUserId") String targetUserId) {
        return ApiResponse.ok(interactionAppService.unfollow(
                SecurityContextHolder.getUserId(), targetUserId));
    }

    /**
     * 拉黑（幂等）
     *
     * @param request 拉黑请求
     * @return 空响应
     */
    @PostMapping("/block")
    public ApiResponse<Void> block(@RequestBody @Valid CommFollowRequest request) {
        interactionAppService.block(CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId()));
        return ApiResponse.ok();
    }

    /**
     * 解除拉黑（幂等）
     *
     * @param targetUserId 被拉黑人
     * @return 空响应
     */
    @DeleteMapping("/block")
    public ApiResponse<Void> unblock(@RequestParam("targetUserId") String targetUserId) {
        interactionAppService.unblock(SecurityContextHolder.getUserId(), targetUserId);
        return ApiResponse.ok();
    }

    /**
     * 举报（US-015）
     *
     * @param request 举报请求
     * @return 空响应
     */
    @PostMapping("/report")
    public ApiResponse<Void> report(@RequestBody @Valid CommReportCreateRequest request) {
        reportAppService.report(CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId()));
        return ApiResponse.ok();
    }
}

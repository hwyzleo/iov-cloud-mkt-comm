package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPrivacyRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPrivacyView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommProfileView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommProfileAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端个人主页 / 隐私设置 API（US-011 / US-012）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1")
public class MobileCommUserController {

    private final CommProfileAppService profileAppService;

    /**
     * 个人主页
     *
     * @param userId 目标用户
     * @return 主页视图
     */
    @GetMapping("/user/{userId}/profile")
    public ApiResponse<CommProfileView> profile(@PathVariable("userId") String userId) {
        return ApiResponse.ok(profileAppService.profile(SecurityContextHolder.getUserId(), userId));
    }

    /**
     * 用户发布帖子（物理分页）
     *
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 帖子分页
     */
    @GetMapping("/user/{userId}/posts")
    public ApiResponse<CommPageView<CommPostView>> posts(
            @PathVariable("userId") String userId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(profileAppService.posts(
                SecurityContextHolder.getUserId(), userId, page, size));
    }

    /**
     * 用户收藏（按收藏可见性判定）
     *
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 帖子分页
     */
    @GetMapping("/user/{userId}/favorites")
    public ApiResponse<CommPageView<CommPostView>> favorites(
            @PathVariable("userId") String userId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(profileAppService.favorites(
                SecurityContextHolder.getUserId(), userId, page, size));
    }

    /**
     * 粉丝列表
     *
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 粉丝分页
     */
    @GetMapping("/user/{userId}/followers")
    public ApiResponse<CommPageView<CommUserRefView>> followers(
            @PathVariable("userId") String userId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(profileAppService.followers(
                SecurityContextHolder.getUserId(), userId, page, size));
    }

    /**
     * 关注列表
     *
     * @param userId 目标用户
     * @param page   页码
     * @param size   页大小
     * @return 关注分页
     */
    @GetMapping("/user/{userId}/following")
    public ApiResponse<CommPageView<CommUserRefView>> following(
            @PathVariable("userId") String userId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(profileAppService.following(
                SecurityContextHolder.getUserId(), userId, page, size));
    }

    /**
     * 查询自己的隐私设置
     *
     * @return 隐私设置视图
     */
    @GetMapping("/privacy")
    public ApiResponse<CommPrivacyView> privacy() {
        return ApiResponse.ok(profileAppService.privacy(SecurityContextHolder.getUserId()));
    }

    /**
     * 更新隐私设置
     *
     * @param request 隐私设置请求
     * @return 隐私设置视图
     */
    @PutMapping("/privacy")
    public ApiResponse<CommPrivacyView> updatePrivacy(@RequestBody @Valid CommPrivacyRequest request) {
        return ApiResponse.ok(profileAppService.updatePrivacy(
                CommWebAssembler.toCmd(request, SecurityContextHolder.getUserId())));
    }
}

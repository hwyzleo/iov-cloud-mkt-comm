package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupJoinApplyRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupJoinHandleRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupMuteRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupTransferRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPostCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupMemberView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupAppService;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupMemberAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区手机端群组 API（MKT-COMM-DSN-CR-002 US-028 / US-029 / US-030 / US-031 / US-032）。
 * <p>
 * 群组浏览/加入/退出/成员/群内信息流与群内发帖要求登录；群管理端点仅群主/管理员可用，
 * 身份只取安全上下文（不信任请求体自报操作人）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1")
public class MobileCommGroupController {

    private final CommGroupAppService groupAppService;
    private final CommGroupMemberAppService memberAppService;

    /**
     * 群组列表（类型筛选 + 关键词搜索，排除私密群，物理分页）
     *
     * @param type    群组类型（可空）
     * @param keyword 关键词（可空）
     * @param page    页码
     * @param size    页大小
     * @return 群组分页
     */
    @GetMapping("/group")
    public ApiResponse<CommPageView<CommGroupView>> list(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(groupAppService.list(SecurityContextHolder.getUserId(), type, keyword, page, size));
    }

    /**
     * 群组详情（含成员数、加入方式、当前用户关系与角色）
     *
     * @param groupId 群组标识
     * @return 群组视图
     */
    @GetMapping("/group/{groupId}")
    public ApiResponse<CommGroupView> detail(@PathVariable("groupId") String groupId) {
        return ApiResponse.ok(groupAppService.detail(SecurityContextHolder.getUserId(), groupId));
    }

    /**
     * 加入 / 申请加入（按 join_mode 分流）
     *
     * @param groupId 群组标识
     * @param request 申请理由（审核制可空）
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/join")
    public ApiResponse<CommGroupView> join(
            @PathVariable("groupId") String groupId,
            @RequestBody(required = false) CommGroupJoinApplyRequest request) {
        String userId = SecurityContextHolder.getUserId();
        return ApiResponse.ok(memberAppService.join(userId, groupId,
                request == null ? null : request.getApplyReason()));
    }

    /**
     * 退出群组
     *
     * @param groupId 群组标识
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/leave")
    public ApiResponse<CommGroupView> leave(@PathVariable("groupId") String groupId) {
        return ApiResponse.ok(memberAppService.leave(SecurityContextHolder.getUserId(), groupId));
    }

    /**
     * 成员列表（仅群成员，物理分页）
     *
     * @param groupId 群组标识
     * @param page    页码
     * @param size    页大小
     * @return 成员分页
     */
    @GetMapping("/group/{groupId}/members")
    public ApiResponse<CommPageView<CommGroupMemberView>> members(
            @PathVariable("groupId") String groupId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(groupAppService.members(
                SecurityContextHolder.getUserId(), groupId, page, size));
    }

    /**
     * 群内信息流（仅成员，物理分页）
     *
     * @param groupId 群组标识
     * @param page    页码
     * @param size    页大小
     * @return 帖子分页
     */
    @GetMapping("/group/{groupId}/posts")
    public ApiResponse<CommPageView<CommPostView>> posts(
            @PathVariable("groupId") String groupId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(groupAppService.posts(
                SecurityContextHolder.getUserId(), groupId, page, size));
    }

    /**
     * 群内发帖（复用发帖，挂 group_id，仍走先审后发）
     *
     * @param groupId 群组标识
     * @param request 发帖请求
     * @return 帖子视图
     */
    @PostMapping("/group/{groupId}/post")
    public ApiResponse<CommPostView> createPost(@PathVariable("groupId") String groupId,
                                                @RequestBody @Valid CommPostCreateRequest request) {
        String userId = SecurityContextHolder.getUserId();
        return ApiResponse.ok(groupAppService.createPost(userId, groupId,
                CommWebAssembler.toCreateCmd(request, userId)));
    }

    /**
     * 移除成员（群主/管理员）
     *
     * @param groupId 群组标识
     * @param userId  目标用户
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/member/{userId}/remove")
    public ApiResponse<CommGroupView> removeMember(@PathVariable("groupId") String groupId,
                                                   @PathVariable("userId") String userId) {
        return ApiResponse.ok(memberAppService.removeMember(
                SecurityContextHolder.getUserId(), groupId, userId));
    }

    /**
     * 群内禁言（群主/管理员）
     *
     * @param groupId 群组标识
     * @param userId  目标用户
     * @param request 禁言请求
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/member/{userId}/mute")
    public ApiResponse<CommGroupView> muteMember(@PathVariable("groupId") String groupId,
                                                 @PathVariable("userId") String userId,
                                                 @RequestBody @Valid CommGroupMuteRequest request) {
        return ApiResponse.ok(memberAppService.muteMember(
                SecurityContextHolder.getUserId(), groupId, userId, request.getDurationMinutes()));
    }

    /**
     * 解除群内禁言（群主/管理员）
     *
     * @param groupId 群组标识
     * @param userId  目标用户
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/member/{userId}/unmute")
    public ApiResponse<CommGroupView> unmuteMember(@PathVariable("groupId") String groupId,
                                                   @PathVariable("userId") String userId) {
        return ApiResponse.ok(memberAppService.unmuteMember(
                SecurityContextHolder.getUserId(), groupId, userId));
    }

    /**
     * 群内置顶（群主/管理员）
     *
     * @param groupId 群组标识
     * @param postId  帖子标识
     * @return 空响应
     */
    @PostMapping("/group/{groupId}/post/{postId}/pin")
    public ApiResponse<Void> pinPost(@PathVariable("groupId") String groupId,
                                     @PathVariable("postId") String postId) {
        groupAppService.pin(SecurityContextHolder.getUserId(), groupId, postId, true);
        return ApiResponse.ok();
    }

    /**
     * 取消群内置顶（群主/管理员）
     *
     * @param groupId 群组标识
     * @param postId  帖子标识
     * @return 空响应
     */
    @PostMapping("/group/{groupId}/post/{postId}/unpin")
    public ApiResponse<Void> unpinPost(@PathVariable("groupId") String groupId,
                                       @PathVariable("postId") String postId) {
        groupAppService.pin(SecurityContextHolder.getUserId(), groupId, postId, false);
        return ApiResponse.ok();
    }

    /**
     * 删除群内帖子（群主/管理员，复用内容管理/下架语义）
     *
     * @param groupId 群组标识
     * @param postId  帖子标识
     * @return 空响应
     */
    @PostMapping("/group/{groupId}/post/{postId}/remove")
    public ApiResponse<Void> removePost(@PathVariable("groupId") String groupId,
                                        @PathVariable("postId") String postId) {
        groupAppService.removePost(SecurityContextHolder.getUserId(), groupId, postId);
        return ApiResponse.ok();
    }

    /**
     * 转让群主（仅群主）
     *
     * @param groupId 群组标识
     * @param request 转让请求
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/transfer")
    public ApiResponse<CommGroupView> transfer(@PathVariable("groupId") String groupId,
                                               @RequestBody @Valid CommGroupTransferRequest request) {
        return ApiResponse.ok(memberAppService.transferOwner(
                SecurityContextHolder.getUserId(), groupId, request.getTargetUserId()));
    }

    /**
     * 解散群组（仅群主）
     *
     * @param groupId 群组标识
     * @return 空响应
     */
    @PostMapping("/group/{groupId}/disband")
    public ApiResponse<Void> disband(@PathVariable("groupId") String groupId) {
        memberAppService.disband(SecurityContextHolder.getUserId(), groupId);
        return ApiResponse.ok();
    }

    /**
     * 审核加入申请（通过）
     *
     * @param groupId   群组标识
     * @param requestId 申请标识
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/join-request/{requestId}/approve")
    public ApiResponse<CommGroupView> approveJoinRequest(
            @PathVariable("groupId") String groupId,
            @PathVariable("requestId") String requestId) {
        return ApiResponse.ok(memberAppService.handleJoinRequest(
                SecurityContextHolder.getUserId(), groupId, requestId, true, null));
    }

    /**
     * 审核加入申请（拒绝）
     *
     * @param groupId   群组标识
     * @param requestId 申请标识
     * @param request   拒绝原因（必填）
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/join-request/{requestId}/reject")
    public ApiResponse<CommGroupView> rejectJoinRequest(
            @PathVariable("groupId") String groupId,
            @PathVariable("requestId") String requestId,
            @RequestBody @Valid CommGroupJoinHandleRequest request) {
        return ApiResponse.ok(memberAppService.handleJoinRequest(
                SecurityContextHolder.getUserId(), groupId, requestId, false, request.getReason()));
    }

    /**
     * 任命管理员（群主/管理员）
     *
     * @param groupId 群组标识
     * @param userId  目标用户
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/member/{userId}/admin")
    public ApiResponse<CommGroupView> grantAdmin(@PathVariable("groupId") String groupId,
                                                 @PathVariable("userId") String userId) {
        return ApiResponse.ok(memberAppService.grantAdmin(
                SecurityContextHolder.getUserId(), groupId, userId));
    }

    /**
     * 撤销管理员（群主/管理员）
     *
     * @param groupId 群组标识
     * @param userId  目标用户
     * @return 群组视图
     */
    @PostMapping("/group/{groupId}/member/{userId}/unadmin")
    public ApiResponse<CommGroupView> revokeAdmin(@PathVariable("groupId") String groupId,
                                                  @PathVariable("userId") String userId) {
        return ApiResponse.ok(memberAppService.revokeAdmin(
                SecurityContextHolder.getUserId(), groupId, userId));
    }
}

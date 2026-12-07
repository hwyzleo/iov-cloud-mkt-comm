package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.support.OperatorResolver;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupUpdateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommGroupAppService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营端群组管理 API（MKT-COMM-DSN-CR-002 US-027 / US-033）。
 * <p>
 * 权限点：mkt:comm:group 建群/编辑/封群/解封/强制解散；mkt:comm:query 列表与群内容管理。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/group")
public class MptCommGroupController {

    private final CommGroupAppService groupAppService;

    /**
     * 创建群组（车友群绑定车系 / 兴趣圈）
     *
     * @param request 建群请求
     * @return 群组视图
     */
    @RequiresPermissions("mkt:comm:group")
    @PostMapping
    public ApiResponse<CommGroupView> create(@RequestBody @Valid CommGroupCreateRequest request) {
        return ApiResponse.ok(groupAppService.create(
                CommWebAssembler.toGroupCmd(request, OperatorResolver.currentOperator())));
    }

    /**
     * 编辑群组
     *
     * @param groupId 群组标识
     * @param request 编辑请求
     * @return 群组视图
     */
    @RequiresPermissions("mkt:comm:group")
    @PutMapping("/{groupId}")
    public ApiResponse<CommGroupView> update(@PathVariable("groupId") String groupId,
                                             @RequestBody @Valid CommGroupUpdateRequest request) {
        return ApiResponse.ok(groupAppService.update(CommWebAssembler.toGroupCmd(
                groupId, request, OperatorResolver.currentOperator())));
    }

    /**
     * 群组管理列表（物理分页，按类型/状态筛选）
     *
     * @param type    类型（可空）
     * @param status  状态（可空）
     * @param keyword 关键词（可空）
     * @param page    页码
     * @param size    页大小
     * @return 群组分页
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/list")
    public ApiResponse<CommPageView<CommGroupView>> list(
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(groupAppService.mptList(type, status, keyword, page, size));
    }

    /**
     * 封群
     *
     * @param groupId 群组标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:group")
    @PostMapping("/{groupId}/ban")
    public ApiResponse<Void> ban(@PathVariable("groupId") String groupId) {
        groupAppService.ban(groupId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 解封
     *
     * @param groupId 群组标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:group")
    @PostMapping("/{groupId}/unban")
    public ApiResponse<Void> unban(@PathVariable("groupId") String groupId) {
        groupAppService.unban(groupId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 强制解散
     *
     * @param groupId 群组标识
     * @return 空响应
     */
    @RequiresPermissions("mkt:comm:group")
    @PostMapping("/{groupId}/disband")
    public ApiResponse<Void> forceDisband(@PathVariable("groupId") String groupId) {
        groupAppService.forceDisband(groupId, OperatorResolver.currentOperator());
        return ApiResponse.ok();
    }

    /**
     * 群组内容管理（复用帖子审核/内容管理）
     *
     * @param groupId 群组标识
     * @param status  帖子状态（可空）
     * @param page    页码
     * @param size    页大小
     * @return 帖子分页
     */
    @RequiresPermissions("mkt:comm:query")
    @GetMapping("/{groupId}/posts")
    public ApiResponse<CommPageView<CommPostView>> posts(
            @PathVariable("groupId") String groupId,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(groupAppService.mptPosts(groupId, status, page, size));
    }
}

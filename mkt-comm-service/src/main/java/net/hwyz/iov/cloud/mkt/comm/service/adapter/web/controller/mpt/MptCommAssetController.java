package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mpt;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommWebAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommAssetUploadRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUploadView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUploadedImageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommAssetAppService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区运营后台图片上传 API（复用 EDD-OSS 直传）。
 * <p>
 * 运营发帖图片由页面直接选文件上传，不再手工粘贴 accessUrl；
 * 与手机端一致：服务端申请预签名 PUT，浏览器直传 COS，再完成确认。
 * <p>
 * 权限点：mkt:comm:publish（与运营发帖/编辑一致）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/comm/v1/image")
public class MptCommAssetController {

    private final CommAssetAppService assetAppService;

    /**
     * 申请图片上传（返回 COS 预签名 PUT 地址）
     *
     * @param request 申请请求
     * @return 上传任务视图
     */
    @RequiresPermissions("mkt:comm:publish")
    @PostMapping("/uploads")
    public ApiResponse<CommUploadView> generate(@RequestBody @Valid CommAssetUploadRequest request) {
        return ApiResponse.ok(assetAppService.generate(CommWebAssembler.toCmd(request)));
    }

    /**
     * 完成图片上传确认
     *
     * @param objectId 上传任务标识
     * @return 已确认图片视图
     */
    @RequiresPermissions("mkt:comm:publish")
    @PostMapping("/uploads/{objectId}/complete")
    public ApiResponse<CommUploadedImageView> complete(@PathVariable("objectId") String objectId) {
        return ApiResponse.ok(assetAppService.complete(objectId));
    }
}

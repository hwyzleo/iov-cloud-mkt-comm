package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.mobile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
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
 * 社区手机端图片上传 API（复用 EDD-OSS 直传）。
 *
 * @author hwyz_leo
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mobile/comm/v1/image")
public class MobileCommAssetController {

    private final CommAssetAppService assetAppService;

    /**
     * 申请图片上传（返回 COS 预签名 PUT 地址）
     *
     * @param request 申请请求
     * @return 上传任务视图
     */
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
    @PostMapping("/uploads/{objectId}/complete")
    public ApiResponse<CommUploadedImageView> complete(@PathVariable("objectId") String objectId) {
        return ApiResponse.ok(assetAppService.complete(objectId));
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 图片上传申请请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommAssetUploadRequest {

    @NotBlank(message = "文件名不能为空")
    private String originalFilename;

    @NotBlank(message = "Content-Type 不能为空")
    private String contentType;

    @NotNull(message = "文件大小不能为空")
    private Long size;
}

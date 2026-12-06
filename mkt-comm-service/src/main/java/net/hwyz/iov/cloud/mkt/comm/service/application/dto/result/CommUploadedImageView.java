package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 已完成上传的图片视图。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommUploadedImageView {

    private String objectId;

    private String objectKey;

    private String accessUrl;

    private String contentType;

    private Long size;

    private String status;
}

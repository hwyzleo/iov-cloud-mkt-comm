package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 图片上传任务视图（EDD-OSS 预签名直传）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommUploadView {

    private String objectId;

    private String objectKey;

    private String uploadUrl;

    private String httpMethod;

    private String contentType;

    private Long expiresAt;
}

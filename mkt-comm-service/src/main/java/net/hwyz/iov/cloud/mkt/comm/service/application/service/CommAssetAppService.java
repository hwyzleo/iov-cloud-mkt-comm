package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.oss.api.service.ImageService;
import net.hwyz.iov.cloud.edd.oss.api.vo.request.GenerateImageUploadRequest;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.ImageObjectResponse;
import net.hwyz.iov.cloud.edd.oss.api.vo.response.ImageUploadResponse;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommAssetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUploadView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUploadedImageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Set;

/**
 * 社区图片上传应用服务（设计 §10：复用 EDD-OSS 直传）。
 * <p>
 * 社区不新建对象存储：服务端申请预签名地址并完成上传确认，端上不直连 OSS。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommAssetAppService {

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");

    private final ImageService imageService;

    private final CommProperties properties;

    /**
     * 申请图片上传（预签名 PUT）
     *
     * @param cmd 申请命令
     * @return 上传任务视图
     */
    public CommUploadView generate(CommAssetCmd cmd) {
        String filename = CommGuard.requireText(cmd.getOriginalFilename(), "文件名", 255);
        String mime = cmd.getContentType() == null ? "" : cmd.getContentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(mime)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "仅允许 JPEG / PNG / WebP 图片");
        }
        if (cmd.getSize() == null || cmd.getSize() <= 0
                || cmd.getSize() > properties.getImageMaxSizeBytes()) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "图片大小必须在 1 字节到 " + properties.getImageMaxSizeBytes() + " 字节之间");
        }
        try {
            ImageUploadResponse upload = imageService.generateUpload(GenerateImageUploadRequest.builder()
                    .originalFilename(filename)
                    .contentType(mime)
                    .size(cmd.getSize())
                    .build());
            if (upload == null || !StringUtils.hasText(upload.getObjectId())
                    || !StringUtils.hasText(upload.getUploadUrl())) {
                throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                        "素材服务未返回有效上传任务");
            }
            return CommUploadView.builder()
                    .objectId(upload.getObjectId())
                    .objectKey(upload.getObjectKey())
                    .uploadUrl(upload.getUploadUrl())
                    .httpMethod(upload.getHttpMethod())
                    .contentType(upload.getContentType())
                    .expiresAt(upload.getExpiresAt())
                    .build();
        } catch (CommException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("社区图片上传任务创建失败: filename={}, contentType={}, size={}, message={}",
                    filename, mime, cmd.getSize(), exception.getMessage());
            throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                    "素材服务暂不可用，请稍后重试", exception);
        }
    }

    /**
     * 完成图片上传确认
     *
     * @param objectId 上传任务标识
     * @return 已确认图片视图
     */
    public CommUploadedImageView complete(String objectId) {
        String id = CommGuard.requireText(objectId, "上传任务标识", 64);
        try {
            ImageObjectResponse image = imageService.completeUpload(id);
            if (image == null || !StringUtils.hasText(image.getAccessUrl())) {
                throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                        "素材服务未返回可访问地址");
            }
            return CommUploadedImageView.builder()
                    .objectId(image.getObjectId())
                    .objectKey(image.getObjectKey())
                    .accessUrl(image.getAccessUrl())
                    .contentType(image.getActualContentType())
                    .size(image.getActualSize())
                    .status(image.getStatus())
                    .build();
        } catch (CommException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("社区图片上传确认失败: objectId={}, message={}", id, exception.getMessage());
            throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                    "图片上传确认失败，请重试", exception);
        }
    }
}

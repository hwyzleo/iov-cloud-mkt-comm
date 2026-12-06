package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 隐私设置请求（US-012）。
 *
 * @author hwyz_leo
 */
@Data
public class CommPrivacyRequest {

    @NotBlank(message = "主页可见性不能为空")
    private String profileVisibility;

    @NotBlank(message = "收藏可见性不能为空")
    private String favoriteVisibility;
}

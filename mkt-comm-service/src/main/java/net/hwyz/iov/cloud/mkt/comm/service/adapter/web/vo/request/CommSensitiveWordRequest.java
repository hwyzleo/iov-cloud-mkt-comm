package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 敏感词维护请求（US-025）。
 *
 * @author hwyz_leo
 */
@Data
public class CommSensitiveWordRequest {

    @NotBlank(message = "敏感词不能为空")
    private String word;

    private String category;

    /**
     * 等级：BLOCK 命中即拦截 / MANUAL 命中转人工
     */
    private String level;

    /**
     * 状态：ENABLED / DISABLED
     */
    private String status;
}

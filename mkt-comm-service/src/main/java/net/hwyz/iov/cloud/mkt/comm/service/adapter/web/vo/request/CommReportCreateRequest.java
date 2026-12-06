package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 举报请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommReportCreateRequest {

    @NotBlank(message = "目标类型不能为空")
    private String targetType;

    @NotBlank(message = "目标标识不能为空")
    private String targetId;

    @NotBlank(message = "举报原因不能为空")
    private String reason;
}

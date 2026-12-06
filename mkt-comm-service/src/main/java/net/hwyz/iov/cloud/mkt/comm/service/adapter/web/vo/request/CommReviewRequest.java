package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 审核请求（通过 / 拒绝）。
 *
 * @author hwyz_leo
 */
@Data
public class CommReviewRequest {

    @NotNull(message = "审核结论不能为空")
    private Boolean approved;

    /**
     * 拒绝原因（拒绝时必填）
     */
    private String reason;
}

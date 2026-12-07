package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 入群申请审批请求（MKT-COMM-DSN-CR-002 US-029）。
 *
 * @author hwyz_leo
 */
@Data
public class CommGroupJoinHandleRequest {

    @NotNull(message = "审批结论不能为空")
    private Boolean approved;

    /**
     * 拒绝原因（拒绝时必填）
     */
    @Size(max = 255, message = "拒绝原因不得超过 255 字")
    private String reason;
}

package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 申请加入群组请求（审核制可选填理由，MKT-COMM-DSN-CR-002 US-029）。
 *
 * @author hwyz_leo
 */
@Data
public class CommGroupJoinApplyRequest {

    @Size(max = 255, message = "申请理由不得超过 255 字")
    private String applyReason;
}

package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 转让群主请求（MKT-COMM-DSN-CR-002 US-032）。
 *
 * @author hwyz_leo
 */
@Data
public class CommGroupTransferRequest {

    @NotBlank(message = "目标用户不能为空")
    @Size(max = 64, message = "目标用户标识不得超过 64 字")
    private String targetUserId;
}

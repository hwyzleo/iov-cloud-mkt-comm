package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 群内禁言请求（MKT-COMM-DSN-CR-002 US-032）。
 *
 * @author hwyz_leo
 */
@Data
public class CommGroupMuteRequest {

    /**
     * 禁言时长（分钟）
     */
    @NotNull(message = "禁言时长不能为空")
    @Min(value = 1, message = "禁言时长必须大于 0 分钟")
    private Integer durationMinutes;
}

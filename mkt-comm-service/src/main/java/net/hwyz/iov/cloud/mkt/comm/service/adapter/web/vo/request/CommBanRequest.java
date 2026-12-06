package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

/**
 * 用户禁言 / 封禁请求（US-023）。
 *
 * @author hwyz_leo
 */
@Data
public class CommBanRequest {

    /**
     * 类型：MUTE 禁言 / BAN 封禁
     */
    @NotBlank(message = "处置类型不能为空")
    private String banType;

    private String reason;

    /**
     * 失效时间（UTC，可空 = 长期）
     */
    private Instant endTime;
}

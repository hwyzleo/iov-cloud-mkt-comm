package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;

import java.time.Instant;

/**
 * 用户禁言 / 封禁命令（US-023）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommBanCmd {

    private String userId;

    private BanType banType;

    private String reason;

    /**
     * 失效时间；null 表示长期
     */
    private Instant endTime;

    private String operator;
}

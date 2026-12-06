package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;

import java.time.Instant;

/**
 * 用户禁言 / 封禁（US-023）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommUserBan {

    private Long id;

    private String banId;

    private String userId;

    private BanType banType;

    private String reason;

    private Instant startTime;

    /**
     * 失效时间；null 表示长期
     */
    private Instant endTime;

    private BanStatus status;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 用户处置视图（US-023）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommBanView {

    private String banId;

    private String userId;

    private String banType;

    private String reason;

    private Instant startTime;

    private Instant endTime;

    private String status;
}

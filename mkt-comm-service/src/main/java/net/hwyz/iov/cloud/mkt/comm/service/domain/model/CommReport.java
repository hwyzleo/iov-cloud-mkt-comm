package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;

import java.time.Instant;

/**
 * 举报记录（US-015、US-021）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommReport {

    private Long id;

    private String reportId;

    private String userId;

    private TargetType targetType;

    private String targetId;

    private String reason;

    private ReportStatus status;

    private ReportHandleResult handleResult;

    private String handleRemark;

    private String handler;

    private Instant handleTime;

    private Instant createTime;

    /**
     * 是否待处理
     *
     * @return 待处理
     */
    public boolean pending() {
        return status == ReportStatus.PENDING;
    }
}

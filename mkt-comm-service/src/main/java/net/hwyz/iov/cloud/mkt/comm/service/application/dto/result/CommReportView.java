package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 举报视图（US-021）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommReportView {

    private String reportId;

    private String userId;

    private String targetType;

    private String targetId;

    private String reason;

    private String status;

    private String handleResult;

    private String handleRemark;

    private String handler;

    private Instant handleTime;

    private Instant createdAt;
}

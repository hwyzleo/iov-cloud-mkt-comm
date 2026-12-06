package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;

/**
 * 举报 / 举报处理命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommReportCmd {

    private String reportId;

    private TargetType targetType;

    private String targetId;

    private String reason;

    private ReportHandleResult handleResult;

    private String handleRemark;

    private String operator;
}

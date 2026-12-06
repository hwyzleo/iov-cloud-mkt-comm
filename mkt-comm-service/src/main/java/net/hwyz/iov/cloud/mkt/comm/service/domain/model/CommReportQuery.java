package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;

/**
 * 举报检索条件（物理分页下沉）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommReportQuery {

    private ReportStatus status;

    private TargetType targetType;

    private int page;

    private int size;
}

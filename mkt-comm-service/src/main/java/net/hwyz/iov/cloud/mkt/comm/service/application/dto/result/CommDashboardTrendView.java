package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 运营看板趋势视图（US-026）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommDashboardTrendView {

    private String period;

    private long postCount;

    private long likeCount;

    private long commentCount;

    private long reportCount;
}

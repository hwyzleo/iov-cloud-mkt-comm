package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 运营看板趋势条目（按日/周/月聚合，US-026）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommDashboardTrend {

    /**
     * 聚合周期标签（yyyy-MM-dd / yyyy-ww / yyyy-MM）
     */
    private String period;

    private long postCount;

    private long likeCount;

    private long commentCount;

    private long reportCount;
}

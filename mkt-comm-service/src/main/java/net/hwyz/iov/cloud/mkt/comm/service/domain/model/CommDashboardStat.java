package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 运营看板聚合结果（US-026）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommDashboardStat {

    private long postCount;

    private long activeUserCount;

    private long likeCount;

    private long commentCount;

    private long favoriteCount;

    private long shareCount;

    private long reportCount;

    private long approvedCount;

    private long rejectedCount;

    private String periodStart;

    private String periodEnd;
}

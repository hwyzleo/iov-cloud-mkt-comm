package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.DashboardGranularity;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardTrend;

import java.time.Instant;
import java.util.List;

/**
 * 运营看板聚合仓储（US-026）。
 *
 * @author hwyz_leo
 */
public interface CommDashboardRepository {

    /**
     * 区间总量统计
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 聚合结果
     */
    CommDashboardStat stat(Instant start, Instant end);

    /**
     * 区间趋势（按日/周/月）
     *
     * @param granularity 聚合粒度
     * @param start       开始时间
     * @param end         结束时间
     * @return 趋势列表
     */
    List<CommDashboardTrend> trend(DashboardGranularity granularity, Instant start, Instant end);
}

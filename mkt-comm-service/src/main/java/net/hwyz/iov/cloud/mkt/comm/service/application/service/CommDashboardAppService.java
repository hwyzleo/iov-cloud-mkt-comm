package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDashboardView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.DashboardGranularity;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardTrend;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommDashboardRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 社区运营数据看板应用服务（US-026）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommDashboardAppService {

    private static final int DEFAULT_DAYS = 30;

    private static final int MAX_DAYS = 365;

    private final CommDashboardRepository dashboardRepository;
    private final Clock commClock;

    /**
     * 看板统计（区间总量 + 趋势）
     *
     * @param granularity 聚合粒度
     * @param days        回溯天数
     * @return 看板视图
     */
    public CommDashboardView dashboard(String granularity, Integer days) {
        DashboardGranularity resolved = CommGuard.parseEnum(granularity,
                DashboardGranularity.class, DashboardGranularity.DAY, "granularity");
        int window = days == null ? DEFAULT_DAYS : days;
        if (window <= 0 || window > MAX_DAYS) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "days 必须在 1 到 " + MAX_DAYS + " 之间");
        }
        Instant end = Instant.now(commClock);
        Instant start = end.minus(window, ChronoUnit.DAYS);
        CommDashboardStat stat = dashboardRepository.stat(start, end);
        List<CommDashboardTrend> trend = dashboardRepository.trend(resolved, start, end);
        return CommViewAssembler.toDashboardView(stat, trend, start, end);
    }
}

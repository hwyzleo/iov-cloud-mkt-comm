package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.DashboardGranularity;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardTrend;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommDashboardRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommDashboardMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPeriodCountPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 运营看板聚合仓储实现（数据库侧 COUNT / GROUP BY，不在内存统计明细）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommDashboardRepositoryImpl implements CommDashboardRepository {

    private final CommDashboardMapper dashboardMapper;

    @Override
    public CommDashboardStat stat(Instant start, Instant end) {
        return CommDashboardStat.builder()
                .postCount(dashboardMapper.countPosts(start, end))
                .activeUserCount(dashboardMapper.countActiveUsers(start, end))
                .likeCount(dashboardMapper.countLikes(start, end))
                .commentCount(dashboardMapper.countComments(start, end))
                .favoriteCount(dashboardMapper.countFavorites(start, end))
                .shareCount(dashboardMapper.countShares(start, end))
                .reportCount(dashboardMapper.countReports(start, end))
                .approvedCount(dashboardMapper.countApproved(start, end))
                .rejectedCount(dashboardMapper.countRejected(start, end))
                .activityCommentCount(dashboardMapper.countActivityComments(start, end))
                .activityLikeCount(dashboardMapper.countActivityLikes(start, end))
                .build();
    }

    @Override
    public List<CommDashboardTrend> trend(DashboardGranularity granularity, Instant start, Instant end) {
        String format = switch (granularity) {
            case DAY -> "%Y-%m-%d";
            case WEEK -> "%x-%v";
            case MONTH -> "%Y-%m";
        };
        Map<String, Long> posts = index(dashboardMapper.countPostsByPeriod(format, start, end));
        Map<String, Long> likes = index(dashboardMapper.countLikesByPeriod(format, start, end));
        Map<String, Long> comments = index(dashboardMapper.countCommentsByPeriod(format, start, end));
        Map<String, Long> reports = index(dashboardMapper.countReportsByPeriod(format, start, end));
        Map<String, CommDashboardTrend> merged = new LinkedHashMap<>();
        posts.keySet().forEach(period -> merged.computeIfAbsent(period,
                key -> CommDashboardTrend.builder().period(key).build()));
        likes.keySet().forEach(period -> merged.computeIfAbsent(period,
                key -> CommDashboardTrend.builder().period(key).build()));
        comments.keySet().forEach(period -> merged.computeIfAbsent(period,
                key -> CommDashboardTrend.builder().period(key).build()));
        reports.keySet().forEach(period -> merged.computeIfAbsent(period,
                key -> CommDashboardTrend.builder().period(key).build()));
        return merged.values().stream()
                .peek(trend -> {
                    trend.setPostCount(posts.getOrDefault(trend.getPeriod(), 0L));
                    trend.setLikeCount(likes.getOrDefault(trend.getPeriod(), 0L));
                    trend.setCommentCount(comments.getOrDefault(trend.getPeriod(), 0L));
                    trend.setReportCount(reports.getOrDefault(trend.getPeriod(), 0L));
                })
                .sorted((left, right) -> left.getPeriod().compareTo(right.getPeriod()))
                .collect(Collectors.toList());
    }

    private Map<String, Long> index(List<CommPeriodCountPo> rows) {
        return rows.stream().collect(Collectors.toMap(CommPeriodCountPo::getPeriod,
                row -> row.getTotal() == null ? 0L : row.getTotal(),
                (left, right) -> left, LinkedHashMap::new));
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * 运营数据看板视图（US-026）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommDashboardView {

    private Instant periodStart;

    private Instant periodEnd;

    private long postCount;

    private long activeUserCount;

    private long likeCount;

    private long commentCount;

    private long favoriteCount;

    private long shareCount;

    private long reportCount;

    private long approvedCount;

    private long rejectedCount;

    /**
     * 审核通过率（0~1，无审核样本时为 0）
     */
    private double approvalRate;

    /**
     * 活动互动单列指标（additive；MKT-COMM-DSN-CR-007）
     */
    private CommActivityInteractionView activityInteraction;

    private List<CommDashboardTrendView> trend;
}

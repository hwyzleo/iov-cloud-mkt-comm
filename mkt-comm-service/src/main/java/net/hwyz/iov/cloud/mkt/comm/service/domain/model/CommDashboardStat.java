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

    /**
     * 活动评论量（区间事件数，MKT-COMM-DSN-CR-007：与帖子评论口径隔离）
     */
    private long activityCommentCount;

    /**
     * 活动点赞量（区间事件数，与帖子/评论点赞口径隔离）
     */
    private long activityLikeCount;

    private String periodStart;

    private String periodEnd;
}

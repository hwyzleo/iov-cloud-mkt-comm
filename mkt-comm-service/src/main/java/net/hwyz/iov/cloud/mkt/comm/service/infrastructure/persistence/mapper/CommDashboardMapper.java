package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPeriodCountPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.Instant;
import java.util.List;

/**
 * 运营看板聚合查询 Mapper（US-026）。
 * <p>
 * 仅做数据库侧聚合（COUNT / GROUP BY），不拉取明细行，避免全量查询与内存聚合。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommDashboardMapper {

    /**
     * 发帖量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_post WHERE create_time >= #{start} AND create_time <= #{end}")
    long countPosts(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 活跃用户数（发帖或评论去重）
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(DISTINCT uid) FROM ("
            + "SELECT user_id AS uid FROM comm_post WHERE create_time >= #{start} AND create_time <= #{end} "
            + "UNION SELECT user_id AS uid FROM comm_comment"
            + " WHERE create_time >= #{start} AND create_time <= #{end}) t")
    long countActiveUsers(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 点赞量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_like WHERE target_type <> 'ACTIVITY'"
            + " AND create_time >= #{start} AND create_time <= #{end}")
    long countLikes(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 评论量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_comment WHERE biz_type = 'POST'"
            + " AND create_time >= #{start} AND create_time <= #{end}")
    long countComments(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 活动评论量（与帖子评论口径隔离，MKT-COMM-DSN-CR-007）
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_comment WHERE biz_type = 'ACTIVITY'"
            + " AND create_time >= #{start} AND create_time <= #{end}")
    long countActivityComments(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 活动点赞量（与帖子/评论点赞口径隔离，MKT-COMM-DSN-CR-007）
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_like WHERE target_type = 'ACTIVITY'"
            + " AND create_time >= #{start} AND create_time <= #{end}")
    long countActivityLikes(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 收藏量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_favorite WHERE create_time >= #{start} AND create_time <= #{end}")
    long countFavorites(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 转发量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_post WHERE repost_of_post_id <> ''"
            + " AND create_time >= #{start} AND create_time <= #{end}")
    long countShares(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 举报量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_report WHERE create_time >= #{start} AND create_time <= #{end}")
    long countReports(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 审核通过量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_post WHERE status IN ('PUBLISHED','OFFLINE')"
            + " AND review_time IS NOT NULL AND review_time >= #{start} AND review_time <= #{end}")
    long countApproved(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 审核拒绝量
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return 数量
     */
    @Select("SELECT COUNT(*) FROM comm_post WHERE status = 'REJECTED'"
            + " AND review_time IS NOT NULL AND review_time >= #{start} AND review_time <= #{end}")
    long countRejected(@Param("start") Instant start, @Param("end") Instant end);

    /**
     * 按周期统计发帖量
     *
     * @param format 日期格式
     * @param start  开始时间
     * @param end    结束时间
     * @return 周期计数
     */
    @Select("SELECT DATE_FORMAT(create_time, #{format}) AS period, COUNT(*) AS total FROM comm_post"
            + " WHERE create_time >= #{start} AND create_time <= #{end}"
            + " GROUP BY period ORDER BY period")
    List<CommPeriodCountPo> countPostsByPeriod(@Param("format") String format,
                                               @Param("start") Instant start,
                                               @Param("end") Instant end);

    /**
     * 按周期统计点赞量
     *
     * @param format 日期格式
     * @param start  开始时间
     * @param end    结束时间
     * @return 周期计数
     */
    @Select("SELECT DATE_FORMAT(create_time, #{format}) AS period, COUNT(*) AS total FROM comm_like"
            + " WHERE target_type <> 'ACTIVITY'"
            + " AND create_time >= #{start} AND create_time <= #{end}"
            + " GROUP BY period ORDER BY period")
    List<CommPeriodCountPo> countLikesByPeriod(@Param("format") String format,
                                               @Param("start") Instant start,
                                               @Param("end") Instant end);

    /**
     * 按周期统计评论量
     *
     * @param format 日期格式
     * @param start  开始时间
     * @param end    结束时间
     * @return 周期计数
     */
    @Select("SELECT DATE_FORMAT(create_time, #{format}) AS period, COUNT(*) AS total FROM comm_comment"
            + " WHERE biz_type = 'POST'"
            + " AND create_time >= #{start} AND create_time <= #{end}"
            + " GROUP BY period ORDER BY period")
    List<CommPeriodCountPo> countCommentsByPeriod(@Param("format") String format,
                                                  @Param("start") Instant start,
                                                  @Param("end") Instant end);

    /**
     * 按周期统计举报量
     *
     * @param format 日期格式
     * @param start  开始时间
     * @param end    结束时间
     * @return 周期计数
     */
    @Select("SELECT DATE_FORMAT(create_time, #{format}) AS period, COUNT(*) AS total FROM comm_report"
            + " WHERE create_time >= #{start} AND create_time <= #{end}"
            + " GROUP BY period ORDER BY period")
    List<CommPeriodCountPo> countReportsByPeriod(@Param("format") String format,
                                                 @Param("start") Instant start,
                                                 @Param("end") Instant end);
}

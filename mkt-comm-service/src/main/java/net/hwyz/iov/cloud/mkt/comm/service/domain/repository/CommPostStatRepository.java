package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;

/**
 * 帖子统计仓储（冗余计数，回写不得为负）。
 *
 * @author hwyz_leo
 */
public interface CommPostStatRepository {

    /**
     * 确保统计行存在（幂等）
     *
     * @param postId   帖子标识
     * @param operator 操作人
     * @param now      服务端时间
     */
    void ensure(String postId, String operator, Instant now);

    /**
     * 批量查询统计
     *
     * @param postIds 帖子标识集合
     * @return 帖子标识 → 统计
     */
    Map<String, CommPostStat> findByPostIds(Collection<String> postIds);

    /**
     * 浏览量 +1
     *
     * @param postId   帖子标识
     * @param operator 操作人
     * @param now      服务端时间
     */
    void increaseView(String postId, String operator, Instant now);

    /**
     * 点赞数回写（不小于 0）
     *
     * @param postId   帖子标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int increaseLike(String postId, int delta, String operator, Instant now);

    /**
     * 评论数回写（不小于 0）
     *
     * @param postId   帖子标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int increaseComment(String postId, int delta, String operator, Instant now);

    /**
     * 收藏数回写（不小于 0）
     *
     * @param postId   帖子标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int increaseFavorite(String postId, int delta, String operator, Instant now);

    /**
     * 转发数回写（不小于 0）
     *
     * @param postId   帖子标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int increaseShare(String postId, int delta, String operator, Instant now);
}

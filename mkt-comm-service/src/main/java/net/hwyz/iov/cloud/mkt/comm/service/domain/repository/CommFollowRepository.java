package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;

/**
 * 关注仓储（单向关系，唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
public interface CommFollowRepository {

    /**
     * 幂等写入关注
     *
     * @param followId   关注标识
     * @param followerId 关注人
     * @param followeeId 被关注人
     * @param operator   操作人
     * @param now        服务端时间
     * @return true=新建；false=已存在（幂等命中）
     */
    boolean insertIgnore(String followId, String followerId, String followeeId, String operator, Instant now);

    /**
     * 取消关注
     *
     * @param followerId 关注人
     * @param followeeId 被关注人
     * @return 影响行数（0 表示原本未关注，幂等）
     */
    int delete(String followerId, String followeeId);

    /**
     * 是否已关注
     *
     * @param followerId 关注人
     * @param followeeId 被关注人
     * @return 是否已关注
     */
    boolean exists(String followerId, String followeeId);

    /**
     * 粉丝列表（物理分页）
     *
     * @param followeeId 被关注人
     * @param page       页码
     * @param size       页大小
     * @return 关注人标识分页
     */
    CommPage<String> searchFollowerIds(String followeeId, int page, int size);

    /**
     * 关注列表（物理分页）
     *
     * @param followerId 关注人
     * @param page       页码
     * @param size       页大小
     * @return 被关注人标识分页
     */
    CommPage<String> searchFolloweeIds(String followerId, int page, int size);

    /**
     * 统计粉丝数
     *
     * @param followeeId 被关注人
     * @return 数量
     */
    long countFollower(String followeeId);

    /**
     * 统计关注数
     *
     * @param followerId 关注人
     * @return 数量
     */
    long countFollowee(String followerId);

    /**
     * 批量查询已关注用户
     *
     * @param followerId 关注人
     * @param followees  候选被关注人集合
     * @return 已关注用户标识
     */
    Set<String> findFollowedUserIds(String followerId, Collection<String> followees);
}

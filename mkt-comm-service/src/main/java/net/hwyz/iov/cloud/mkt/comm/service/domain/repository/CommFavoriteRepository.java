package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;

/**
 * 收藏仓储（唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
public interface CommFavoriteRepository {

    /**
     * 幂等写入收藏
     *
     * @param favoriteId 收藏标识
     * @param userId     收藏人
     * @param postId     帖子标识
     * @param operator   操作人
     * @param now        服务端时间
     * @return true=新建；false=已存在（幂等命中）
     */
    boolean insertIgnore(String favoriteId, String userId, String postId, String operator, Instant now);

    /**
     * 取消收藏
     *
     * @param userId 收藏人
     * @param postId 帖子标识
     * @return 影响行数（0 表示原本未收藏，幂等）
     */
    int delete(String userId, String postId);

    /**
     * 是否已收藏
     *
     * @param userId 收藏人
     * @param postId 帖子标识
     * @return 是否已收藏
     */
    boolean exists(String userId, String postId);

    /**
     * 统计用户仍可见的收藏数（帖子已删除/审核拒绝/下架不计入，US-007）
     *
     * @param userId 收藏人
     * @return 可见收藏数
     */
    long countVisibleByUser(String userId);

    /**
     * 批量查询已收藏帖子
     *
     * @param userId  收藏人
     * @param postIds 帖子标识集合
     * @return 已收藏帖子标识
     */
    Set<String> findFavoritedPostIds(String userId, Collection<String> postIds);
}

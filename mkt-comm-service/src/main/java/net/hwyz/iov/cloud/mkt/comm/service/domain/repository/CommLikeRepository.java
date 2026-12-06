package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;

/**
 * 点赞仓储（唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
public interface CommLikeRepository {

    /**
     * 幂等写入点赞
     *
     * @param likeId     点赞标识
     * @param userId     点赞人
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @param operator   操作人
     * @param now        服务端时间
     * @return true=新建；false=已存在（幂等命中）
     */
    boolean insertIgnore(String likeId, String userId, TargetType targetType, String targetId,
                         String operator, Instant now);

    /**
     * 取消点赞
     *
     * @param userId     点赞人
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @return 影响行数（0 表示原本未点赞，幂等）
     */
    int delete(String userId, TargetType targetType, String targetId);

    /**
     * 是否已点赞
     *
     * @param userId     点赞人
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @return 是否已点赞
     */
    boolean exists(String userId, TargetType targetType, String targetId);

    /**
     * 批量查询已点赞目标
     *
     * @param userId     点赞人
     * @param targetType 目标类型
     * @param targetIds  目标标识集合
     * @return 已点赞目标标识
     */
    Set<String> findLikedTargetIds(String userId, TargetType targetType, Collection<String> targetIds);
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommInteractionStat;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;

/**
 * 通用互动目标统计仓储（MKT-COMM-DSN-CR-007）。
 * <p>
 * 计数回写必须幂等且不得为负：先 {@code ensure} 再原子增减，减量以 {@code GREATEST(...,0)} 兜底。
 *
 * @author hwyz_leo
 */
public interface CommInteractionStatRepository {

    /**
     * 确保统计行存在（幂等）
     *
     * @param bizType  目标类型
     * @param bizId    目标标识
     * @param operator 操作人
     * @param now      服务端时间
     */
    void ensure(BizType bizType, String bizId, String operator, Instant now);

    /**
     * 点赞数回写（不小于 0）
     *
     * @param bizType  目标类型
     * @param bizId    目标标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int increaseLike(BizType bizType, String bizId, int delta, String operator, Instant now);

    /**
     * 可见评论数回写（不小于 0）
     *
     * @param bizType  目标类型
     * @param bizId    目标标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int increaseComment(BizType bizType, String bizId, int delta, String operator, Instant now);

    /**
     * 批量查询统计
     *
     * @param bizType 目标类型
     * @param bizIds  目标标识集合
     * @return 目标标识 → 统计（缺失目标不在返回值中）
     */
    Map<String, CommInteractionStat> findByTargets(BizType bizType, Collection<String> bizIds);
}

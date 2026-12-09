package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;

/**
 * 互动目标计数端口（按 {@code bizType} 分派写不同统计表）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2 / §19.4：帖子目标继续写 {@code comm_post_stat}（热榜/信息流口径零变化），
 * 其它目标写 {@code comm_interaction_stat}；评论数只计 VISIBLE，减量不得为负。
 *
 * @author hwyz_leo
 */
public interface InteractionCounter {

    /**
     * 目标类型
     *
     * @return 目标类型
     */
    BizType bizType();

    /**
     * 点赞数回写（不小于 0）
     *
     * @param bizId    目标标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     */
    void increaseLike(String bizId, int delta, String operator, Instant now);

    /**
     * 可见评论数回写（不小于 0）
     *
     * @param bizId    目标标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     */
    void increaseComment(String bizId, int delta, String operator, Instant now);

    /**
     * 批量读取计数（缺失目标返回 0）
     *
     * @param bizIds 目标标识集合
     * @return 目标标识 → 计数
     */
    Map<String, InteractionCounts> counts(Collection<String> bizIds);
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

import java.util.Optional;

/**
 * 互动目标网关（interaction 子域访问目标真相源的唯一端口）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.4（可抽取性约束 2）：interaction 子域<b>不得</b>反向依赖 post/group 子域，
 * 目标存在性与可互动性一律经本端口获取；帖子目标由 post 子域实现，活动目标由 mkt-cms 只读接口实现。
 * <p>
 * 失败语义：目标不存在 → {@code 104030}；当前不可互动 → {@code 104031}；上游不可用 → {@code 104017}（fail-closed）。
 *
 * @author hwyz_leo
 */
public interface InteractionTargetGateway {

    /**
     * 目标类型
     *
     * @return 目标类型
     */
    BizType bizType();

    /**
     * 写前校验（失败即拒绝写入，禁止 fail-open）
     *
     * @param bizId   目标标识
     * @param userId  当前用户
     * @param action  互动动作（评论 / 点赞）
     * @return 目标快照
     */
    InteractionTarget validate(String bizId, String userId, InteractionAction action);

    /**
     * 目标归属人（无作者目标返回 {@code null}）
     *
     * @param bizId 目标标识
     * @return 归属人；活动等无作者目标为 {@code null}
     */
    String ownerId(String bizId);

    /**
     * 读前校验（读路径不得依赖目标真相源，活动目标实现为空操作）
     *
     * @param bizId 目标标识
     */
    void requireReadable(String bizId);

    /**
     * 读取缓存快照（不触发上游调用；无快照时返回空）
     *
     * @param bizId 目标标识
     * @return 快照
     */
    Optional<InteractionTarget> snapshot(String bizId);
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

/**
 * 互动通知策略（按 {@code bizType} 分派「是否通知目标作者」）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2：帖子互动照常通知作者；活动无作者 → 点赞不通知、评论不通知作者，
 * 仅楼中楼回复（REPLY）与 @提及（MENTION）照常由调用方发出。
 *
 * @author hwyz_leo
 */
public interface InteractionNotificationPolicy {

    /**
     * 目标类型
     *
     * @return 目标类型
     */
    BizType bizType();

    /**
     * 评论是否通知目标作者
     *
     * @return 是否通知
     */
    boolean notifyOwnerOnComment();

    /**
     * 点赞是否通知目标作者
     *
     * @return 是否通知
     */
    boolean notifyOwnerOnLike();
}

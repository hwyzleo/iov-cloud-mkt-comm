package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

/**
 * 无作者目标的通知策略（活动：不通知作者；仅 REPLY / MENTION 由调用方发出）。
 *
 * @author hwyz_leo
 */
public class OwnerlessInteractionNotificationPolicy implements InteractionNotificationPolicy {

    @Override
    public BizType bizType() {
        return BizType.ACTIVITY;
    }

    @Override
    public boolean notifyOwnerOnComment() {
        return false;
    }

    @Override
    public boolean notifyOwnerOnLike() {
        return false;
    }
}

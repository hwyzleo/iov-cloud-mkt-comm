package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

/**
 * 帖子互动通知策略（既有口径：评论通知作者、点赞通知作者）。
 *
 * @author hwyz_leo
 */
public class PostInteractionNotificationPolicy implements InteractionNotificationPolicy {

    @Override
    public BizType bizType() {
        return BizType.POST;
    }

    @Override
    public boolean notifyOwnerOnComment() {
        return true;
    }

    @Override
    public boolean notifyOwnerOnLike() {
        return true;
    }
}

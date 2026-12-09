package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

/**
 * 互动目标快照。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.3：{@code ownerId} 为 {@code null} 表示目标无作者（如活动），
 * 调用方据此短路拉黑校验与作者通知；<b>禁止</b>用空串表达「无作者」。
 *
 * @author hwyz_leo
 */
public class InteractionTarget {

    private final BizType bizType;

    private final String bizId;

    private final String ownerId;

    private final boolean commentable;

    private final boolean likeable;

    private InteractionTarget(BizType bizType, String bizId, String ownerId,
                              boolean commentable, boolean likeable) {
        this.bizType = bizType;
        this.bizId = bizId;
        this.ownerId = ownerId;
        this.commentable = commentable;
        this.likeable = likeable;
    }

    /**
     * 构造目标快照
     *
     * @param bizType     目标类型
     * @param bizId       目标标识
     * @param ownerId     目标归属人（可空）
     * @param commentable 是否可评论
     * @param likeable    是否可点赞
     * @return 目标快照
     */
    public static InteractionTarget of(BizType bizType, String bizId, String ownerId,
                                       boolean commentable, boolean likeable) {
        return new InteractionTarget(bizType, bizId, ownerId, commentable, likeable);
    }

    public BizType getBizType() {
        return bizType;
    }

    public String getBizId() {
        return bizId;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public boolean isCommentable() {
        return commentable;
    }

    public boolean isLikeable() {
        return likeable;
    }

    /**
     * 目标是否有作者（活动等运营内容无作者）
     *
     * @return 是否有作者
     */
    public boolean ownerPresent() {
        return ownerId != null && !ownerId.isBlank();
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 站内通知类型（US-017）。
 *
 * @author hwyz_leo
 */
public enum NotificationType {

    /**
     * 帖子被评论
     */
    COMMENT,

    /**
     * 评论被回复
     */
    REPLY,

    /**
     * 被点赞
     */
    LIKE,

    /**
     * 被关注
     */
    FOLLOW,

    /**
     * 被 @提及
     */
    MENTION,

    /**
     * 帖子审核结果
     */
    POST_REVIEW,

    /**
     * 举报处理结果
     */
    REPORT_RESULT
}

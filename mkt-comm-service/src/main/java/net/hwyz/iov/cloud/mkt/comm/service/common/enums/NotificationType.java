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
    REPORT_RESULT,

    /**
     * 新的群组加入申请（通知群主/管理员，MKT-COMM-DSN-CR-002 US-029）
     */
    GROUP_JOIN_REQUEST,

    /**
     * 群组加入申请结果（通知申请人，MKT-COMM-DSN-CR-002 US-029）
     */
    GROUP_JOIN_RESULT,

    /**
     * 群成员处置（被移除/群禁言/转让群主等，MKT-COMM-DSN-CR-002 US-032）
     */
    GROUP_MEMBER_ACTION
}

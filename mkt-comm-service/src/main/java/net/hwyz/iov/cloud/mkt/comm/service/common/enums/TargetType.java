package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 互动目标类型（点赞 / 举报）。
 *
 * @author hwyz_leo
 */
public enum TargetType {

    /**
     * 帖子
     */
    POST,

    /**
     * 评论
     */
    COMMENT,

    /**
     * 活动（MKT-COMM-DSN-CR-007：可点赞；不可作为举报目标）
     */
    ACTIVITY
}

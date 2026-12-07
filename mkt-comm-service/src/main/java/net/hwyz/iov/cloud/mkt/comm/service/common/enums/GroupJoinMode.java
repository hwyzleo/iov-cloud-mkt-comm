package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 群组加入方式（MKT-COMM-DSN-CR-002 §13.2 / US-029）。
 *
 * @author hwyz_leo
 */
public enum GroupJoinMode {

    /**
     * 自由加入：立即入群
     */
    FREE,

    /**
     * 需审核：生成加入申请，群主/管理员审核
     */
    REVIEW,

    /**
     * 邀请制：仅被邀请用户可加入（本期仅落状态，邀请链路后续 CR）
     */
    INVITE,

    /**
     * 私密：拒绝主动申请（本期仅落状态，邀请/运营拉入后续 CR）
     */
    PRIVATE;

    /**
     * 是否允许用户自助申请加入（含生成申请）
     *
     * @return 是否允许
     */
    public boolean selfJoinable() {
        return this == FREE || this == REVIEW;
    }
}

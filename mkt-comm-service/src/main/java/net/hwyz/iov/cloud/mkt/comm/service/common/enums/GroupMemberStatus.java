package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 群成员状态（MKT-COMM-DSN-CR-002 §13.2）。
 *
 * @author hwyz_leo
 */
public enum GroupMemberStatus {

    /**
     * 正常在群
     */
    NORMAL,

    /**
     * 已主动退出
     */
    QUIT,

    /**
     * 被移除（踢出 / 群组解散）
     */
    REMOVED;

    /**
     * 是否在群
     *
     * @return 是否在群
     */
    public boolean active() {
        return this == NORMAL;
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 加入申请状态（MKT-COMM-DSN-CR-002 §13.2 / US-029）。
 *
 * @author hwyz_leo
 */
public enum GroupJoinRequestStatus {

    /**
     * 待审核
     */
    PENDING,

    /**
     * 已通过
     */
    APPROVED,

    /**
     * 已拒绝
     */
    REJECTED;

    /**
     * 是否待处理
     *
     * @return 是否待处理
     */
    public boolean pending() {
        return this == PENDING;
    }
}

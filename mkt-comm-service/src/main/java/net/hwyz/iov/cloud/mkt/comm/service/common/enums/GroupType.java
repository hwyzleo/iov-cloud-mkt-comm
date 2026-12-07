package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 群组类型（MKT-COMM-DSN-CR-002 §13.2 / US-027）。
 *
 * @author hwyz_leo
 */
public enum GroupType {

    /**
     * 车友群：必须绑定车系车型（EDD-MDM 主数据）
     */
    CAR_FRIEND,

    /**
     * 兴趣圈：自由创建，不绑定车系车型
     */
    INTEREST;

    /**
     * 是否必须绑定车系车型
     *
     * @return 是否必填
     */
    public boolean vehicleSeriesRequired() {
        return this == CAR_FRIEND;
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 当前用户与群组的关系（US-028 群组详情展示）。
 *
 * @author hwyz_leo
 */
public enum GroupRelation {

    /**
     * 未加入
     */
    NONE,

    /**
     * 已提交申请待审核
     */
    PENDING,

    /**
     * 普通成员
     */
    MEMBER,

    /**
     * 管理员
     */
    ADMIN,

    /**
     * 群主
     */
    OWNER;

    /**
     * 是否在群（成员及以上）
     *
     * @return 是否在群
     */
    public boolean member() {
        return this == MEMBER || this == ADMIN || this == OWNER;
    }
}

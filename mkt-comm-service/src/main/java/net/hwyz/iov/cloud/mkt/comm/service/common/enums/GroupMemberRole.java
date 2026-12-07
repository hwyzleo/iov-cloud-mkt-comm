package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 群成员角色（MKT-COMM-DSN-CR-002 §13.2 / US-030）。
 *
 * @author hwyz_leo
 */
public enum GroupMemberRole {

    /**
     * 群主（1 名）
     */
    OWNER,

    /**
     * 管理员（0~N，由群主任命）
     */
    ADMIN,

    /**
     * 普通成员
     */
    MEMBER;

    /**
     * 是否具备群内管理权限（群主 / 管理员）
     *
     * @return 是否有管理权限
     */
    public boolean manager() {
        return this == OWNER || this == ADMIN;
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 群组状态（MKT-COMM-DSN-CR-002 §13.2 / US-033）。
 *
 * @author hwyz_leo
 */
public enum GroupStatus {

    /**
     * 正常
     */
    NORMAL,

    /**
     * 已封禁：禁止新成员加入与群内新增内容，存量可查看
     */
    BANNED,

    /**
     * 已解散：成员关系全部解除，按不存在处理
     */
    DISBANDED;

    /**
     * 是否可加入新成员
     *
     * @return 是否可加入
     */
    public boolean joinable() {
        return this == NORMAL;
    }

    /**
     * 是否可新增内容
     *
     * @return 是否可新增
     */
    public boolean writable() {
        return this == NORMAL;
    }

    /**
     * 是否已解散
     *
     * @return 是否已解散
     */
    public boolean disbanded() {
        return this == DISBANDED;
    }
}

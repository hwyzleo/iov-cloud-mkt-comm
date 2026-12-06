package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 评论状态（US-004 / US-020）。
 *
 * @author hwyz_leo
 */
public enum CommentStatus {

    /**
     * 待审核（命中敏感词转人工）
     */
    PENDING,

    /**
     * 展示中
     */
    VISIBLE,

    /**
     * 已隐藏（审核拒绝或运营下架）
     */
    HIDDEN,

    /**
     * 已删除（作者自删或运营强制删除）
     */
    DELETED;

    /**
     * 是否对外可见
     *
     * @return 是否可见
     */
    public boolean visible() {
        return this == VISIBLE;
    }
}

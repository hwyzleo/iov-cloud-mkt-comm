package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 帖子状态（US-003 状态机）。
 * <p>
 * DRAFT → PENDING_REVIEW → PUBLISHED / REJECTED / DELETED / OFFLINE；
 * OFFLINE 记录下架前状态，恢复时回到原状态（US-022）。
 *
 * @author hwyz_leo
 */
public enum PostStatus {

    /**
     * 草稿
     */
    DRAFT,

    /**
     * 待审核（先审后发）
     */
    PENDING_REVIEW,

    /**
     * 已发布（进入信息流）
     */
    PUBLISHED,

    /**
     * 审核拒绝
     */
    REJECTED,

    /**
     * 已删除（作者自删或运营强制删除）
     */
    DELETED,

    /**
     * 已下架（运营处置，不展示）
     */
    OFFLINE;

    /**
     * 是否对社区可见（详情/信息流/搜索/互动）
     *
     * @return 是否可见
     */
    public boolean visible() {
        return this == PUBLISHED;
    }
}

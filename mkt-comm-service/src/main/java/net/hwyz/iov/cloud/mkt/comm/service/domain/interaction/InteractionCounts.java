package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

/**
 * 互动目标计数快照。
 *
 * @author hwyz_leo
 */
public class InteractionCounts {

    private final long likeCount;

    private final long commentCount;

    private InteractionCounts(long likeCount, long commentCount) {
        this.likeCount = likeCount;
        this.commentCount = commentCount;
    }

    /**
     * 构造计数快照
     *
     * @param likeCount    点赞数
     * @param commentCount 可见评论数
     * @return 计数快照
     */
    public static InteractionCounts of(long likeCount, long commentCount) {
        return new InteractionCounts(likeCount, commentCount);
    }

    public long getLikeCount() {
        return likeCount;
    }

    public long getCommentCount() {
        return commentCount;
    }
}

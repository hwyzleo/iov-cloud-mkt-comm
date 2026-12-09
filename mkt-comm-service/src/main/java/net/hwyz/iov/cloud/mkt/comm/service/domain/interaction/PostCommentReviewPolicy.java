package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;

/**
 * 帖子评论审核策略（后审：命中转人工才待审，其余直接展示）。
 * <p>
 * 与 CR-001～CR-006 的既有口径完全一致（MKT-COMM-DSN-CR-007 INV-5）。
 *
 * @author hwyz_leo
 */
public class PostCommentReviewPolicy implements CommentReviewPolicy {

    @Override
    public BizType bizType() {
        return BizType.POST;
    }

    @Override
    public CommentStatus decide(SensitiveLevel hit) {
        return hit == SensitiveLevel.MANUAL ? CommentStatus.PENDING : CommentStatus.VISIBLE;
    }
}

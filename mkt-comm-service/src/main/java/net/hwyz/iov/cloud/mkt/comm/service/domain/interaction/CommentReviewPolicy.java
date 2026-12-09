package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;

/**
 * 评论审核策略（按 {@code bizType} 分派落库状态）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2：帖子评论维持后审（命中转人工才待审）；
 * 活动评论先审后发（全量人工，机审直通开关打开时无命中则自动通过）。
 *
 * @author hwyz_leo
 */
public interface CommentReviewPolicy {

    /**
     * 目标类型
     *
     * @return 目标类型
     */
    BizType bizType();

    /**
     * 决定落库状态（{@code BLOCK} 已在调用前拒绝，不会进入本方法）
     *
     * @param hit 敏感词命中等级（未命中为 {@code null}）
     * @return 落库状态
     */
    CommentStatus decide(SensitiveLevel hit);
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;

/**
 * 活动评论审核策略（先审后发 + 机审直通开关）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2：
 * <ul>
 *   <li>开关关闭（默认）：全量人工先审——命中转人工级与无命中一律 {@code PENDING}；</li>
 *   <li>开关打开：无命中自动通过（{@code VISIBLE}），命中转人工级仍 {@code PENDING}；</li>
 *   <li>命中拦截级在调用本策略前已被拒绝（{@code 104005}）。</li>
 * </ul>
 *
 * @author hwyz_leo
 */
public class ActivityCommentReviewPolicy implements CommentReviewPolicy {

    private final boolean autoPass;

    public ActivityCommentReviewPolicy(boolean autoPass) {
        this.autoPass = autoPass;
    }

    @Override
    public BizType bizType() {
        return BizType.ACTIVITY;
    }

    @Override
    public CommentStatus decide(SensitiveLevel hit) {
        if (hit == SensitiveLevel.MANUAL) {
            return CommentStatus.PENDING;
        }
        return autoPass ? CommentStatus.VISIBLE : CommentStatus.PENDING;
    }
}

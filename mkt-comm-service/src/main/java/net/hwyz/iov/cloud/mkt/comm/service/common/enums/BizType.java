package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 互动目标类型（可承载评论与点赞的业务对象）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.3：互动目标身份统一为 {@code bizType + bizId}（INV-1）；
 * 计数、审核、通知一律按本枚举分派到注册策略（INV-7），禁止 {@code if (POST) else} 二元分支。
 * 注意与 {@link TargetType} 的区别：{@code COMMENT} 是点赞/举报目标但<b>不是</b>互动目标。
 *
 * @author hwyz_leo
 */
public enum BizType {

    /**
     * 帖子
     */
    POST,

    /**
     * 活动（内容由 mkt-cms 提供，互动由 mkt-comm 承载）
     */
    ACTIVITY;

    /**
     * 点赞/举报目标类型折算为互动目标类型
     *
     * @param targetType 点赞/举报目标类型
     * @return 互动目标类型；{@code COMMENT} 无对应互动目标时返回 {@code null}
     */
    public static BizType fromTargetType(TargetType targetType) {
        if (targetType == null) {
            return null;
        }
        return switch (targetType) {
            case POST -> POST;
            case ACTIVITY -> ACTIVITY;
            case COMMENT -> null;
        };
    }
}

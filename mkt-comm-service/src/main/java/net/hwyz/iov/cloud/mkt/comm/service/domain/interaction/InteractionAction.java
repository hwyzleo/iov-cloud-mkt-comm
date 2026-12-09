package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

/**
 * 互动动作（写前目标校验的维度）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.3：活动的「可评论 / 可点赞」开关按动作分别判定，
 * 避免 {@code commentable=false} 误拦点赞（反之亦然）；帖子目标两侧恒允许（状态可见性由帖子校验）。
 *
 * @author hwyz_leo
 */
public enum InteractionAction {

    /**
     * 发表评论（含楼中楼回复）
     */
    COMMENT,

    /**
     * 点赞
     */
    LIKE
}

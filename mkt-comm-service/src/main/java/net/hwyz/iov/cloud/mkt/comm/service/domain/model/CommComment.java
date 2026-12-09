package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;

import java.time.Instant;

/**
 * 社区评论（楼中楼：rootId 指向一级评论，parentId 指向直接父评论）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommComment {

    private Long id;

    private String commentId;

    /**
     * 互动目标类型（MKT-COMM-DSN-CR-007：与 bizId 共同构成唯一目标身份）
     */
    @Builder.Default
    private BizType bizType = BizType.POST;

    /**
     * 互动目标业务标识（帖子 / 活动）
     */
    private String bizId;

    /**
     * 【废弃·保留一版】帖子业务标识；活动评论为 {@code null}，权威字段为 {@code bizType + bizId}
     */
    private String postId;

    private String userId;

    private String content;

    /**
     * 根评论标识；一级评论为 "0"
     */
    private String rootId;

    /**
     * 直接父评论标识；一级评论为 "0"
     */
    private String parentId;

    /**
     * 被回复人（楼中楼展示）
     */
    private String replyToUserId;

    private Long likeCount;

    private CommentStatus status;

    /**
     * 下架前状态（用于恢复）
     */
    private CommentStatus preOfflineStatus;

    private Boolean sensitiveHit;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 是否为一级评论
     *
     * @return 是否一级评论
     */
    public boolean rootComment() {
        return rootId == null || "0".equals(rootId);
    }

    /**
     * 归一化互动目标：{@code bizType} 缺省 POST；{@code bizId} 缺省取 {@code postId}（兼容旧调用）
     *
     * @return 归一化后的评论
     */
    public CommComment normalizeTarget() {
        BizType type = bizType == null ? BizType.POST : bizType;
        String target = bizId == null || bizId.isBlank() ? postId : bizId;
        return toBuilder().bizType(type).bizId(target == null ? null : target).build();
    }

    /**
     * 是否可审核（待审）
     *
     * @param status 当前状态
     * @return 是否可审核
     */
    public static boolean reviewable(CommentStatus status) {
        return status == CommentStatus.PENDING;
    }

    /**
     * 是否可下架（展示中）
     *
     * @param status 当前状态
     * @return 是否可下架
     */
    public static boolean offlinable(CommentStatus status) {
        return status == CommentStatus.VISIBLE;
    }

    /**
     * 是否可恢复（已隐藏 / 已下架）
     *
     * @param status 当前状态
     * @return 是否可恢复
     */
    public static boolean restorable(CommentStatus status) {
        return status == CommentStatus.HIDDEN;
    }

    /**
     * 是否可删除（未删除）
     *
     * @param status 当前状态
     * @return 是否可删除
     */
    public static boolean deletable(CommentStatus status) {
        return status != null && status != CommentStatus.DELETED;
    }
}

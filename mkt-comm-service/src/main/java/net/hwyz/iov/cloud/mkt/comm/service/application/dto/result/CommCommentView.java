package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 评论视图（楼中楼）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCommentView {

    private String commentId;

    /**
     * 互动目标类型（MKT-COMM-DSN-CR-007：POST / ACTIVITY）
     */
    private String bizType;

    /**
     * 互动目标业务标识（与 bizType 共同构成唯一目标身份）
     */
    private String bizId;

    /**
     * 【废弃·保留一版】帖子标识；活动评论为 {@code null}（禁止空串）
     */
    private String postId;

    private String userId;

    /**
     * 作者昵称（CIAM 来源；缺失/降级为 {@code null}，不用 userId 冒充）
     */
    private String authorName;

    /**
     * 作者头像地址（CIAM 来源；缺失/降级为 {@code null}）
     */
    private String authorAvatarUrl;

    private String content;

    private String rootId;

    private String parentId;

    private String replyToUserId;

    private long likeCount;

    private String status;

    private boolean liked;

    private long replyCount;

    private Instant createdAt;
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

/**
 * 帖子视图（信息流摘要 / 详情共用）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommPostView {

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

    /**
     * 图片（信息流截断为前 N 张，详情返回全部）
     */
    private List<String> images;

    private List<String> topics;

    private String status;

    /**
     * 内容来源（USER 用户发布 / OPERATOR 运营发布，MKT-COMM-DSN-CR-006）
     */
    private String source;

    private String rejectReason;

    /**
     * 敏感词命中标记（命中转人工）
     */
    private boolean sensitiveHit;

    private String repostOfPostId;

    /**
     * 所属群组标识（空串表示全局帖子）
     */
    private String groupId;

    /**
     * 群内置顶
     */
    private boolean groupPinned;

    /**
     * 转发原帖已删除/不可见
     */
    private boolean originalDeleted;

    private CommStatView stat;

    private boolean liked;

    private boolean favorited;

    private boolean followed;

    private Instant createdAt;

    private Instant updatedAt;
}

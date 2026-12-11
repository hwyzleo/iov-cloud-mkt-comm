package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/**
 * 社区聚合搜索 - 帖子条目（只读）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3.3：字段与 {@link CommunityFeedItemResponse} 一致（同一装配逻辑），
 * 但<b>不含</b>当前用户个性化状态（点赞/收藏/关注），{@code viewer} 仅用于双向拉黑排除；
 * 作者昵称/头像缺失或 CIAM 不可用时为 {@code null}。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunitySearchPostItemResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 帖子业务标识
     */
    private String postId;

    /**
     * 作者（复用现有用户体系 userId）
     */
    private String userId;

    /**
     * 作者昵称（来源 SEC-CIAM；缺失或降级为 {@code null}）
     */
    private String authorName;

    /**
     * 作者头像地址（来源 SEC-CIAM；缺失或降级为 {@code null}）
     */
    private String authorAvatarUrl;

    /**
     * 正文纯文本
     */
    private String content;

    /**
     * 图片地址（最多前 N 张，九宫格口径）
     */
    private List<String> images;

    /**
     * 话题名称
     */
    private List<String> topics;

    /**
     * 所属群组标识（空串表示全局帖子）
     */
    private String groupId;

    /**
     * 浏览量
     */
    private long viewCount;

    /**
     * 点赞数
     */
    private long likeCount;

    /**
     * 评论数
     */
    private long commentCount;

    /**
     * 发布时间（UTC）
     */
    private Instant createdAt;
}

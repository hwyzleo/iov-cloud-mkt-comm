package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/**
 * 社区信息流条目（探索页「社区信息流」组件只读出参）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.3：仅返回公开可见的已发布帖子，不含待审核/已删除/已下架内容，
 * 也不含当前用户个性化状态（点赞/收藏/关注），由调用方按自身会话补齐。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunityFeedItemResponse implements Serializable {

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

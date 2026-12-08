package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;

import java.time.Instant;
import java.util.List;

/**
 * 社区帖子。
 * <p>
 * MKT-COMM-DSN-CR-001 §4：先审后发，状态机
 * 草稿 → 待审核 → 已发布 / 审核拒绝 / 已删除 / 已下架；
 * 作者编辑后重新进入待审核，运营下架记录下架前状态以支持恢复（US-002、US-003、US-022）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommPost {

    private Long id;

    private String postId;

    /**
     * 作者（复用现有用户体系 userId）
     */
    private String userId;

    /**
     * 纯文本正文
     */
    private String content;

    /**
     * 转发原帖标识；空串表示原创
     */
    private String repostOfPostId;

    /**
     * 所属群组标识；空串表示全局帖子（MKT-COMM-DSN-CR-002 US-031）
     */
    private String groupId;

    /**
     * 群内置顶（仅群内信息流排序生效，MKT-COMM-DSN-CR-002 US-032）
     */
    private Boolean groupPinned;

    private PostStatus status;

    /**
     * 内容来源（USER 用户发布 / OPERATOR 运营发布，MKT-COMM-DSN-CR-006 US-037）
     */
    private PostSource source;

    /**
     * 下架前状态（仅 OFFLINE 有值）
     */
    private PostStatus preOfflineStatus;

    /**
     * 敏感词命中标记（命中转人工）
     */
    private Boolean sensitiveHit;

    private String reviewUser;

    private Instant reviewTime;

    private String rejectReason;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 图片（详情全部；信息流截断）
     */
    private List<CommPostImage> images;

    /**
     * 话题标识
     */
    private List<String> topicIds;

    /**
     * 话题名称
     */
    private List<String> topicNames;

    /**
     * 统计
     */
    private CommPostStat stat;

    /**
     * 是否转发帖
     *
     * @return 是否转发
     */
    public boolean repost() {
        return repostOfPostId != null && !repostOfPostId.isEmpty();
    }

    /**
     * 是否群内帖子
     *
     * @return 是否群内帖子
     */
    public boolean inGroup() {
        return groupId != null && !groupId.isEmpty();
    }

    /**
     * 是否运营后台发布（来源判定，MKT-COMM-DSN-CR-006）
     *
     * @return 是否运营发布
     */
    public boolean operatorSource() {
        return source == PostSource.OPERATOR;
    }

    /**
     * 是否已软删除
     *
     * @return 是否删除
     */
    public boolean deleted() {
        return status == PostStatus.DELETED;
    }

    /**
     * 作者是否可编辑（待审核 / 已发布）
     *
     * @param status 当前状态
     * @return 是否可编辑
     */
    public static boolean editable(PostStatus status) {
        return status == PostStatus.PENDING_REVIEW || status == PostStatus.PUBLISHED;
    }

    /**
     * 是否可审核（仅待审核）
     *
     * @param status 当前状态
     * @return 是否可审核
     */
    public static boolean reviewable(PostStatus status) {
        return status == PostStatus.PENDING_REVIEW;
    }

    /**
     * 是否可下架（已发布）
     *
     * @param status 当前状态
     * @return 是否可下架
     */
    public static boolean offlinable(PostStatus status) {
        return status == PostStatus.PUBLISHED;
    }

    /**
     * 是否可恢复（已下架）
     *
     * @param status 当前状态
     * @return 是否可恢复
     */
    public static boolean restorable(PostStatus status) {
        return status == PostStatus.OFFLINE;
    }

    /**
     * 是否可删除（未删除）
     *
     * @param status 当前状态
     * @return 是否可删除
     */
    public static boolean deletable(PostStatus status) {
        return status != null && status != PostStatus.DELETED;
    }
}

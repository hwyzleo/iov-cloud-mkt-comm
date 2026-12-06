package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;

import java.time.Instant;
import java.util.Collection;

/**
 * 帖子检索条件（物理分页下沉）。
 * <p>
 * 关注流用 {@code followerId} 以 SQL 子查询表达「作者 ∈ 关注集合」，
 * 收藏列表用 {@code favoritedByUserId} 表达「帖子 ∈ 收藏集合」，
 * 拉黑过滤用 {@code excludeUserIds} 在 SQL 层排除，禁止内存过滤。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommPostQuery {

    private PostStatus status;

    private String userId;

    private String followerId;

    private String favoritedByUserId;

    private String topicId;

    private String keyword;

    private Collection<String> excludeUserIds;

    private Instant startTime;

    private Instant endTime;

    private int page;

    private int size;

    /**
     * 是否按发布时间倒序（默认是）
     */
    private boolean latestFirst = true;
}

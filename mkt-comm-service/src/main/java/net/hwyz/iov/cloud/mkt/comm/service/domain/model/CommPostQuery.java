package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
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

    /**
     * 内容来源过滤（USER / OPERATOR，可空=不限；MKT-COMM-DSN-CR-006）
     */
    private PostSource source;

    private String userId;

    private String followerId;

    private String favoritedByUserId;

    private String topicId;

    /**
     * 群组标识（群内信息流过滤，MKT-COMM-DSN-CR-002 US-031）
     */
    private String groupId;

    private String keyword;

    private Collection<String> excludeUserIds;

    private Instant startTime;

    private Instant endTime;

    private int page;

    private int size;

    /**
     * 是否按发布时间倒序（默认是：信息流/搜索/主页/收藏/运营列表均为最新优先）
     * <p>
     * 必须使用 {@code @Builder.Default}：否则 Lombok 生成器会把该字段置为 Java 默认值 {@code false}，
     * 导致 {@code CommPostRepositoryImpl#search} 落到升序分支（信息流变成最早优先）。
     */
    @Builder.Default
    private boolean latestFirst = true;

    /**
     * 是否按热度（浏览+点赞+评论）优先排序（探索页信息流只读接口）
     */
    private boolean hotFirst;
}

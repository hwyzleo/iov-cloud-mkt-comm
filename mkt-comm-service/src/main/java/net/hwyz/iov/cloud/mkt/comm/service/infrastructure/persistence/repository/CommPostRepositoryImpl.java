package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommFeedCursor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommPostMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 社区帖子仓储实现（列表查询全部走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommPostRepositoryImpl implements CommPostRepository {

    /**
     * 探索页热度分（浏览 + 点赞 + 评论 * 2），与探索页只读服务排序口径一致
     */
    private static final String HOT_SCORE_EXPR = "(SELECT IFNULL(s.like_count, 0)"
            + " + IFNULL(s.comment_count, 0) * 2 + IFNULL(s.view_count, 0)"
            + " FROM comm_post_stat s WHERE s.post_id = comm_post.post_id)";

    private final CommPostMapper postMapper;

    @Override
    public Optional<CommPost> findByPostId(String postId) {
        return Optional.ofNullable(postMapper.selectOne(new QueryWrapper<CommPostPo>()
                        .eq("post_id", postId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public List<CommPost> findByPostIds(Collection<String> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return List.of();
        }
        return postMapper.selectList(new QueryWrapper<CommPostPo>()
                        .in("post_id", postIds)).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void insert(CommPost post) {
        postMapper.insert(CommConverter.fromDomain(post));
    }

    @Override
    public int updateContent(CommPost post, Collection<PostStatus> expectedStatuses) {
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", post.getPostId())
                .in("status", expectedStatuses.stream().map(Enum::name).collect(Collectors.toList()))
                .set("content", post.getContent())
                .set("repost_of_post_id", post.getRepostOfPostId() == null ? "" : post.getRepostOfPostId())
                .set("status", PostStatus.PENDING_REVIEW.name())
                .set("sensitive_hit", Boolean.TRUE.equals(post.getSensitiveHit()) ? 1 : 0)
                .set("review_user", null)
                .set("review_time", null)
                .set("reject_reason", null)
                .set("modify_by", post.getModifyBy())
                .set("modify_time", post.getModifyTime());
        return postMapper.update(null, wrapper);
    }

    @Override
    public int updatePublishedContent(CommPost post, Collection<PostStatus> expectedStatuses) {
        // MKT-COMM-DSN-CR-006 §18.7：运营编辑保持已发布，不重置审核字段（与作者编辑重新送审区分）
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", post.getPostId())
                .in("status", expectedStatuses.stream().map(Enum::name).collect(Collectors.toList()))
                .set("content", post.getContent())
                .set("sensitive_hit", Boolean.TRUE.equals(post.getSensitiveHit()) ? 1 : 0)
                .set("modify_by", post.getModifyBy())
                .set("modify_time", post.getModifyTime());
        return postMapper.update(null, wrapper);
    }

    @Override
    public int updateReview(String postId, PostStatus from, PostStatus to, String reviewUser, Instant reviewTime,
                            String reason, String operator, Instant now) {
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", postId)
                .eq("status", from.name())
                .set("status", to.name())
                .set("review_user", reviewUser)
                .set("review_time", reviewTime)
                .set("reject_reason", reason)
                .set("modify_by", operator)
                .set("modify_time", now);
        return postMapper.update(null, wrapper);
    }

    @Override
    public int offline(String postId, PostStatus expected, String operator, Instant now) {
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", postId)
                .eq("status", expected.name())
                .set("pre_offline_status", expected.name())
                .set("status", PostStatus.OFFLINE.name())
                .set("modify_by", operator)
                .set("modify_time", now);
        return postMapper.update(null, wrapper);
    }

    @Override
    public int restore(String postId, PostStatus restored, String operator, Instant now) {
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", postId)
                .eq("status", PostStatus.OFFLINE.name())
                .set("status", restored.name())
                .set("pre_offline_status", null)
                .set("modify_by", operator)
                .set("modify_time", now);
        return postMapper.update(null, wrapper);
    }

    @Override
    public int delete(String postId, Collection<PostStatus> expectedStatuses, String operator, Instant now) {
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", postId)
                .in("status", expectedStatuses.stream().map(Enum::name).collect(Collectors.toList()))
                .set("status", PostStatus.DELETED.name())
                .set("pre_offline_status", null)
                .set("modify_by", operator)
                .set("modify_time", now);
        return postMapper.update(null, wrapper);
    }

    @Override
    public int updateGroupPinned(String postId, String groupId, boolean pinned, String operator, Instant now) {
        UpdateWrapper<CommPostPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", postId)
                .eq("group_id", groupId)
                .ne("status", PostStatus.DELETED.name())
                .set("group_pinned", pinned ? 1 : 0)
                .set("modify_by", operator)
                .set("modify_time", now);
        return postMapper.update(null, wrapper);
    }

    @Override
    public CommPage<CommPost> search(CommPostQuery query) {
        QueryWrapper<CommPostPo> wrapper = new QueryWrapper<>();
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        if (query.getSource() != null) {
            // 内容来源筛选（USER / OPERATOR，MKT-COMM-DSN-CR-006）
            wrapper.eq("source", query.getSource().name());
        }
        if (StringUtils.hasText(query.getUserId())) {
            wrapper.eq("user_id", query.getUserId().trim());
        }
        if (StringUtils.hasText(query.getFollowerId())) {
            wrapper.apply("user_id IN (SELECT followee_id FROM comm_follow WHERE follower_id = {0})",
                    query.getFollowerId().trim());
        }
        if (StringUtils.hasText(query.getFavoritedByUserId())) {
            wrapper.apply("post_id IN (SELECT post_id FROM comm_favorite WHERE user_id = {0})",
                    query.getFavoritedByUserId().trim());
        }
        if (StringUtils.hasText(query.getTopicId())) {
            wrapper.apply("post_id IN (SELECT post_id FROM comm_post_topic WHERE topic_id = {0})",
                    query.getTopicId().trim());
        }
        if (StringUtils.hasText(query.getGroupId())) {
            wrapper.eq("group_id", query.getGroupId().trim());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("content", query.getKeyword().trim());
        }
        if (query.getExcludeUserIds() != null && !query.getExcludeUserIds().isEmpty()) {
            wrapper.notIn("user_id", query.getExcludeUserIds());
        }
        if (query.getStartTime() != null) {
            wrapper.ge("create_time", query.getStartTime());
        }
        if (query.getEndTime() != null) {
            wrapper.le("create_time", query.getEndTime());
        }
        if (query.isHotFirst()) {
            // 探索页信息流：按浏览 + 点赞 + 评论的轻量综合热度排序（不引入推荐算法，US-034）
            wrapper.last("ORDER BY " + HOT_SCORE_EXPR + " DESC, create_time DESC, id DESC");
        } else if (StringUtils.hasText(query.getGroupId())) {
            // 群内信息流：群内置顶优先，其余按发布时间倒序（US-032）
            wrapper.orderByDesc("group_pinned").orderByDesc("create_time").orderByDesc("id");
        } else if (query.isLatestFirst()) {
            wrapper.orderByDesc("create_time").orderByDesc("id");
        } else {
            wrapper.orderByAsc("create_time").orderByAsc("id");
        }
        Page<CommPostPo> result = postMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommPost>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public List<CommPost> searchKeyset(boolean hot, CommFeedCursor cursor, int limit) {
        QueryWrapper<CommPostPo> wrapper = new QueryWrapper<>();
        wrapper.eq("status", PostStatus.PUBLISHED.name());
        if (cursor != null) {
            // 时间参数用 Timestamp 绑定，避免 Instant 在 JDBC 侧类型协商差异
            Timestamp anchor = Timestamp.from(cursor.getCreateTime());
            if (hot) {
                wrapper.apply("(" + HOT_SCORE_EXPR + " < {0} OR (" + HOT_SCORE_EXPR + " = {0}"
                                + " AND (create_time < {1} OR (create_time = {1} AND id < {2}))))",
                        cursor.getScore(), anchor, cursor.getId());
            } else {
                wrapper.apply("(create_time < {0} OR (create_time = {0} AND id < {1}))",
                        anchor, cursor.getId());
            }
        }
        if (hot) {
            wrapper.last("ORDER BY " + HOT_SCORE_EXPR + " DESC, create_time DESC, id DESC");
        } else {
            wrapper.orderByDesc("create_time").orderByDesc("id");
        }
        Page<CommPostPo> result = postMapper.selectPage(new Page<>(1, limit, false), wrapper);
        return result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList());
    }

    @Override
    public long countMatchedUsers(String keyword) {
        return postMapper.countMatchedUsers(keyword);
    }

    @Override
    public CommPage<String> searchUserIds(String keyword, int page, int size) {
        long total = postMapper.countMatchedUsers(keyword);
        if (total == 0) {
            return CommPage.<String>builder().items(List.of()).total(0).page(page).size(size).build();
        }
        List<String> items = postMapper.searchUserIds(keyword, page * size, size);
        return CommPage.<String>builder().items(items).total(total).page(page).size(size).build();
    }

    @Override
    public long countByUser(String userId, PostStatus status) {
        return postMapper.selectCount(new QueryWrapper<CommPostPo>()
                .eq("user_id", userId)
                .eq("status", status.name()));
    }
}

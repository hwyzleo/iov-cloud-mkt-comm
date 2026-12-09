package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommCommentQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommCommentMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommCommentPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 社区评论仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommCommentRepositoryImpl implements CommCommentRepository {

    private final CommCommentMapper commentMapper;

    @Override
    public Optional<CommComment> findByCommentId(String commentId) {
        return Optional.ofNullable(commentMapper.selectOne(new QueryWrapper<CommCommentPo>()
                        .eq("comment_id", commentId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public void insert(CommComment comment) {
        commentMapper.insert(CommConverter.fromDomain(comment));
    }

    @Override
    public CommPage<CommComment> search(CommCommentQuery query) {
        QueryWrapper<CommCommentPo> wrapper = new QueryWrapper<>();
        BizType bizType = query.getBizType();
        String bizId = StringUtils.hasText(query.getBizId()) ? query.getBizId().trim() : null;
        if (bizId == null && StringUtils.hasText(query.getPostId())) {
            // 过渡期兼容：postId 等价于 bizType=POST + bizId=postId（MKT-COMM-DSN-CR-007）
            bizId = query.getPostId().trim();
            bizType = BizType.POST;
        }
        // 来源维度与目标标识解耦：仅按来源筛选时也必须过滤 biz_type（审核列表「来源」下拉只传 bizType）
        if (bizType != null) {
            wrapper.eq("biz_type", bizType.name());
        }
        if (bizId != null) {
            wrapper.eq("biz_id", bizId);
        }
        if (query.getRootId() != null) {
            wrapper.eq("root_id", query.getRootId());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        } else if (StringUtils.hasText(query.getIncludePendingForUser())) {
            // 本人待审可见：保留 status 范围以命中 idx_comment_biz_root，再用 OR 收敛到本人
            wrapper.in("status", CommentStatus.VISIBLE.name(), CommentStatus.PENDING.name())
                    .and(nested -> nested.eq("status", CommentStatus.VISIBLE.name())
                            .or().eq("user_id", query.getIncludePendingForUser().trim()));
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("content", query.getKeyword().trim());
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<CommCommentPo> result = commentMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommComment>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public long countReplies(String rootId) {
        return commentMapper.selectCount(new QueryWrapper<CommCommentPo>()
                .eq("root_id", rootId)
                .eq("status", CommentStatus.VISIBLE.name()));
    }

    @Override
    public Map<String, Long> countRepliesByRootIds(Collection<String> rootIds) {
        if (rootIds == null || rootIds.isEmpty()) {
            return Map.of();
        }
        return commentMapper.selectList(new QueryWrapper<CommCommentPo>()
                        .select("root_id")
                        .in("root_id", rootIds)
                        .eq("status", CommentStatus.VISIBLE.name())).stream()
                .collect(Collectors.groupingBy(CommCommentPo::getRootId, LinkedHashMap::new,
                        Collectors.counting()));
    }

    @Override
    public int updateStatus(String commentId, CommentStatus from, CommentStatus to, String operator, Instant now) {
        UpdateWrapper<CommCommentPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("comment_id", commentId)
                .eq("status", from.name())
                .set("status", to.name())
                .set("modify_by", operator)
                .set("modify_time", now);
        return commentMapper.update(null, wrapper);
    }

    @Override
    public int offline(String commentId, CommentStatus expected, String operator, Instant now) {
        UpdateWrapper<CommCommentPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("comment_id", commentId)
                .eq("status", expected.name())
                .set("pre_offline_status", expected.name())
                .set("status", CommentStatus.HIDDEN.name())
                .set("modify_by", operator)
                .set("modify_time", now);
        return commentMapper.update(null, wrapper);
    }

    @Override
    public int restore(String commentId, CommentStatus restored, String operator, Instant now) {
        UpdateWrapper<CommCommentPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("comment_id", commentId)
                .eq("status", CommentStatus.HIDDEN.name())
                .set("status", restored.name())
                .set("pre_offline_status", null)
                .set("modify_by", operator)
                .set("modify_time", now);
        return commentMapper.update(null, wrapper);
    }

    @Override
    public int increaseLikeCount(String commentId, int delta) {
        UpdateWrapper<CommCommentPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("comment_id", commentId)
                .setSql("like_count = GREATEST(like_count + " + delta + ", 0)");
        return commentMapper.update(null, wrapper);
    }
}

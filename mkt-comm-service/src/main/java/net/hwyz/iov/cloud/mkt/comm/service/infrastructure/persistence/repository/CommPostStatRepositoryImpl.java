package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommPostStatMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostStatPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 帖子统计仓储实现（计数回写使用 GREATEST 兜底，不允许出现负值）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommPostStatRepositoryImpl implements CommPostStatRepository {

    private final CommPostStatMapper postStatMapper;

    @Override
    public void ensure(String postId, String operator, Instant now) {
        if (postStatMapper.selectCount(new QueryWrapper<CommPostStatPo>()
                .eq("post_id", postId)) > 0) {
            return;
        }
        CommPostStatPo po = new CommPostStatPo();
        po.setPostId(postId);
        po.setViewCount(0L);
        po.setLikeCount(0L);
        po.setCommentCount(0L);
        po.setFavoriteCount(0L);
        po.setShareCount(0L);
        po.setCreateBy(operator);
        po.setCreateTime(now);
        po.setModifyBy(operator);
        po.setModifyTime(now);
        try {
            postStatMapper.insert(po);
        } catch (DuplicateKeyException ignored) {
            // 并发首次写入：唯一约束兜底，视为已存在
        }
    }

    @Override
    public Map<String, CommPostStat> findByPostIds(Collection<String> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Map.of();
        }
        return postStatMapper.selectList(new QueryWrapper<CommPostStatPo>()
                        .in("post_id", postIds)).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toMap(CommPostStat::getPostId, stat -> stat,
                        (left, right) -> left, LinkedHashMap::new));
    }

    @Override
    public void increaseView(String postId, String operator, Instant now) {
        update(postId, "view_count", 1, operator, now);
    }

    @Override
    public int increaseLike(String postId, int delta, String operator, Instant now) {
        return update(postId, "like_count", delta, operator, now);
    }

    @Override
    public int increaseComment(String postId, int delta, String operator, Instant now) {
        return update(postId, "comment_count", delta, operator, now);
    }

    @Override
    public int increaseFavorite(String postId, int delta, String operator, Instant now) {
        return update(postId, "favorite_count", delta, operator, now);
    }

    @Override
    public int increaseShare(String postId, int delta, String operator, Instant now) {
        return update(postId, "share_count", delta, operator, now);
    }

    private int update(String postId, String column, int delta, String operator, Instant now) {
        UpdateWrapper<CommPostStatPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("post_id", postId)
                .setSql(column + " = GREATEST(" + column + " + " + delta + ", 0)")
                .set("modify_by", operator)
                .set("modify_time", now);
        return postStatMapper.update(null, wrapper);
    }
}

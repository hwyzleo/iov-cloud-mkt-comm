package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFavoriteRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommFavoriteMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommFavoritePo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 收藏仓储实现（唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommFavoriteRepositoryImpl implements CommFavoriteRepository {

    private final CommFavoriteMapper favoriteMapper;

    @Override
    public boolean insertIgnore(String favoriteId, String userId, String postId, String operator, Instant now) {
        CommFavoritePo po = new CommFavoritePo();
        po.setFavoriteId(favoriteId);
        po.setUserId(userId);
        po.setPostId(postId);
        po.setCreateBy(operator);
        po.setCreateTime(now);
        po.setModifyBy(operator);
        po.setModifyTime(now);
        try {
            favoriteMapper.insert(po);
            return true;
        } catch (DuplicateKeyException exception) {
            return false;
        }
    }

    @Override
    public int delete(String userId, String postId) {
        return favoriteMapper.delete(new QueryWrapper<CommFavoritePo>()
                .eq("user_id", userId)
                .eq("post_id", postId));
    }

    @Override
    public long countVisibleByUser(String userId) {
        return favoriteMapper.selectCount(new QueryWrapper<CommFavoritePo>()
                .eq("user_id", userId)
                .apply("post_id IN (SELECT post_id FROM comm_post WHERE status = 'PUBLISHED')"));
    }

    @Override
    public Set<String> findFavoritedPostIds(String userId, Collection<String> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Set.of();
        }
        return favoriteMapper.selectList(new QueryWrapper<CommFavoritePo>()
                        .select("post_id")
                        .eq("user_id", userId)
                        .in("post_id", postIds)).stream()
                .map(CommFavoritePo::getPostId)
                .collect(Collectors.toSet());
    }

    @Override
    public boolean exists(String userId, String postId) {
        return favoriteMapper.selectCount(new QueryWrapper<CommFavoritePo>()
                .eq("user_id", userId)
                .eq("post_id", postId)) > 0;
    }
}

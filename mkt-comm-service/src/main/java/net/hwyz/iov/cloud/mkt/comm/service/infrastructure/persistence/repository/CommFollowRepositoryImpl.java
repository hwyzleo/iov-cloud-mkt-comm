package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommFollowMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommFollowPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 关注仓储实现（单向关系，唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommFollowRepositoryImpl implements CommFollowRepository {

    private final CommFollowMapper followMapper;

    @Override
    public boolean insertIgnore(String followId, String followerId, String followeeId,
                                String operator, Instant now) {
        CommFollowPo po = new CommFollowPo();
        po.setFollowId(followId);
        po.setFollowerId(followerId);
        po.setFolloweeId(followeeId);
        po.setCreateBy(operator);
        po.setCreateTime(now);
        po.setModifyBy(operator);
        po.setModifyTime(now);
        try {
            followMapper.insert(po);
            return true;
        } catch (DuplicateKeyException exception) {
            return false;
        }
    }

    @Override
    public int delete(String followerId, String followeeId) {
        return followMapper.delete(new QueryWrapper<CommFollowPo>()
                .eq("follower_id", followerId)
                .eq("followee_id", followeeId));
    }

    @Override
    public boolean exists(String followerId, String followeeId) {
        return followMapper.selectCount(new QueryWrapper<CommFollowPo>()
                .eq("follower_id", followerId)
                .eq("followee_id", followeeId)) > 0;
    }

    @Override
    public CommPage<String> searchFollowerIds(String followeeId, int page, int size) {
        Page<CommFollowPo> result = followMapper.selectPage(new Page<>(page + 1L, size),
                new QueryWrapper<CommFollowPo>().eq("followee_id", followeeId)
                        .orderByDesc("create_time").orderByDesc("id"));
        List<String> items = result.getRecords().stream()
                .map(CommFollowPo::getFollowerId).collect(Collectors.toList());
        return CommPage.<String>builder().items(items).total(result.getTotal())
                .page(page).size(size).build();
    }

    @Override
    public CommPage<String> searchFolloweeIds(String followerId, int page, int size) {
        Page<CommFollowPo> result = followMapper.selectPage(new Page<>(page + 1L, size),
                new QueryWrapper<CommFollowPo>().eq("follower_id", followerId)
                        .orderByDesc("create_time").orderByDesc("id"));
        List<String> items = result.getRecords().stream()
                .map(CommFollowPo::getFolloweeId).collect(Collectors.toList());
        return CommPage.<String>builder().items(items).total(result.getTotal())
                .page(page).size(size).build();
    }

    @Override
    public Set<String> findFollowedUserIds(String followerId, Collection<String> followees) {
        if (followees == null || followees.isEmpty()) {
            return Set.of();
        }
        return followMapper.selectList(new QueryWrapper<CommFollowPo>()
                        .select("followee_id")
                        .eq("follower_id", followerId)
                        .in("followee_id", followees)).stream()
                .map(CommFollowPo::getFolloweeId)
                .collect(Collectors.toSet());
    }

    @Override
    public long countFollower(String followeeId) {
        return followMapper.selectCount(new QueryWrapper<CommFollowPo>()
                .eq("followee_id", followeeId));
    }

    @Override
    public long countFollowee(String followerId) {
        return followMapper.selectCount(new QueryWrapper<CommFollowPo>()
                .eq("follower_id", followerId));
    }
}

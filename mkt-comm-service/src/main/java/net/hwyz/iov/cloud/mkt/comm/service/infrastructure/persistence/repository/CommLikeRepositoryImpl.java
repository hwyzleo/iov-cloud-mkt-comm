package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommLikeMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommLikePo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 点赞仓储实现（唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommLikeRepositoryImpl implements CommLikeRepository {

    private final CommLikeMapper likeMapper;

    @Override
    public boolean insertIgnore(String likeId, String userId, TargetType targetType, String targetId,
                                String operator, Instant now) {
        CommLikePo po = new CommLikePo();
        po.setLikeId(likeId);
        po.setUserId(userId);
        po.setTargetType(targetType.name());
        po.setTargetId(targetId);
        po.setCreateBy(operator);
        po.setCreateTime(now);
        po.setModifyBy(operator);
        po.setModifyTime(now);
        try {
            likeMapper.insert(po);
            return true;
        } catch (DuplicateKeyException exception) {
            return false;
        }
    }

    @Override
    public int delete(String userId, TargetType targetType, String targetId) {
        return likeMapper.delete(new QueryWrapper<CommLikePo>()
                .eq("user_id", userId)
                .eq("target_type", targetType.name())
                .eq("target_id", targetId));
    }

    @Override
    public boolean exists(String userId, TargetType targetType, String targetId) {
        return likeMapper.selectCount(new QueryWrapper<CommLikePo>()
                .eq("user_id", userId)
                .eq("target_type", targetType.name())
                .eq("target_id", targetId)) > 0;
    }

    @Override
    public Set<String> findLikedTargetIds(String userId, TargetType targetType, Collection<String> targetIds) {
        if (targetIds == null || targetIds.isEmpty()) {
            return Set.of();
        }
        return likeMapper.selectList(new QueryWrapper<CommLikePo>()
                        .select("target_id")
                        .eq("user_id", userId)
                        .eq("target_type", targetType.name())
                        .in("target_id", targetIds)).stream()
                .map(CommLikePo::getTargetId)
                .collect(Collectors.toSet());
    }
}

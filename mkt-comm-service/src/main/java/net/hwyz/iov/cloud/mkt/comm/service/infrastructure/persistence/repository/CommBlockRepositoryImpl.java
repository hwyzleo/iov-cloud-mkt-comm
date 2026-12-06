package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommBlockMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommBlockPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 拉黑仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommBlockRepositoryImpl implements CommBlockRepository {

    private final CommBlockMapper blockMapper;

    @Override
    public boolean insertIgnore(String blockId, String userId, String blockedUserId,
                                String operator, Instant now) {
        CommBlockPo po = new CommBlockPo();
        po.setBlockId(blockId);
        po.setUserId(userId);
        po.setBlockedUserId(blockedUserId);
        po.setCreateBy(operator);
        po.setCreateTime(now);
        po.setModifyBy(operator);
        po.setModifyTime(now);
        try {
            blockMapper.insert(po);
            return true;
        } catch (DuplicateKeyException exception) {
            return false;
        }
    }

    @Override
    public int delete(String userId, String blockedUserId) {
        return blockMapper.delete(new QueryWrapper<CommBlockPo>()
                .eq("user_id", userId)
                .eq("blocked_user_id", blockedUserId));
    }

    @Override
    public List<String> findBlockedUserIds(String userId) {
        return blockMapper.selectList(new QueryWrapper<CommBlockPo>()
                        .select("blocked_user_id")
                        .eq("user_id", userId)).stream()
                .map(CommBlockPo::getBlockedUserId)
                .collect(Collectors.toList());
    }

    @Override
    public List<String> findBlockerUserIds(String userId) {
        return blockMapper.selectList(new QueryWrapper<CommBlockPo>()
                        .select("user_id")
                        .eq("blocked_user_id", userId)).stream()
                .map(CommBlockPo::getUserId)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsEither(String userId, String otherId) {
        if (userId == null || otherId == null || userId.equals(otherId)) {
            return false;
        }
        return blockMapper.selectCount(new QueryWrapper<CommBlockPo>()
                .and(wrapper -> wrapper
                        .eq("user_id", userId).eq("blocked_user_id", otherId))
                .or(wrapper -> wrapper
                        .eq("user_id", otherId).eq("blocked_user_id", userId))) > 0;
    }
}

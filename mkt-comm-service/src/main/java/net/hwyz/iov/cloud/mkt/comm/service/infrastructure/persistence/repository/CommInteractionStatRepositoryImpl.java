package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommInteractionStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommInteractionStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommInteractionStatMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommInteractionStatPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 通用互动目标统计仓储实现（MKT-COMM-DSN-CR-007）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommInteractionStatRepositoryImpl implements CommInteractionStatRepository {

    private final CommInteractionStatMapper statMapper;

    @Override
    public void ensure(BizType bizType, String bizId, String operator, Instant now) {
        statMapper.ensure(bizType.name(), bizId, operator, now);
    }

    @Override
    public int increaseLike(BizType bizType, String bizId, int delta, String operator, Instant now) {
        if (delta == 0) {
            return 0;
        }
        ensure(bizType, bizId, operator, now);
        return statMapper.increaseLike(bizType.name(), bizId, delta, operator, now);
    }

    @Override
    public int increaseComment(BizType bizType, String bizId, int delta, String operator, Instant now) {
        if (delta == 0) {
            return 0;
        }
        ensure(bizType, bizId, operator, now);
        return statMapper.increaseComment(bizType.name(), bizId, delta, operator, now);
    }

    @Override
    public Map<String, CommInteractionStat> findByTargets(BizType bizType, Collection<String> bizIds) {
        if (bizType == null || bizIds == null || bizIds.isEmpty()) {
            return Map.of();
        }
        Map<String, CommInteractionStat> stats = new LinkedHashMap<>();
        statMapper.selectList(new QueryWrapper<CommInteractionStatPo>()
                        .eq("biz_type", bizType.name())
                        .in("biz_id", bizIds))
                .stream()
                .filter(po -> StringUtils.hasText(po.getBizId()))
                .forEach(po -> stats.put(po.getBizId(), CommConverter.toDomain(po)));
        return stats;
    }
}

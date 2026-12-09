package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.interaction;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounter;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounts;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommInteractionStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommInteractionStatRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 通用互动目标计数（{@code comm_interaction_stat}）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2：仅用于非帖子目标（当前为活动），
 * 与 {@code comm_post_stat} 完全隔离，保证活动互动不进入热榜/信息流/搜索/看板帖子口径。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class GenericInteractionCounter implements InteractionCounter {

    private final CommInteractionStatRepository statRepository;

    @Override
    public BizType bizType() {
        return BizType.ACTIVITY;
    }

    @Override
    public void increaseLike(String bizId, int delta, String operator, Instant now) {
        statRepository.increaseLike(bizType(), bizId, delta, operator, now);
    }

    @Override
    public void increaseComment(String bizId, int delta, String operator, Instant now) {
        statRepository.increaseComment(bizType(), bizId, delta, operator, now);
    }

    @Override
    public Map<String, InteractionCounts> counts(Collection<String> bizIds) {
        Map<String, InteractionCounts> counts = new LinkedHashMap<>();
        if (bizIds == null || bizIds.isEmpty()) {
            return counts;
        }
        for (Map.Entry<String, CommInteractionStat> entry
                : statRepository.findByTargets(bizType(), bizIds).entrySet()) {
            CommInteractionStat stat = entry.getValue();
            counts.put(entry.getKey(), InteractionCounts.of(
                    stat.getLikeCount() == null ? 0L : stat.getLikeCount(),
                    stat.getCommentCount() == null ? 0L : stat.getCommentCount()));
        }
        return counts;
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.interaction;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounter;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounts;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 帖子互动计数（委托既有 {@code comm_post_stat}，口径零变化）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2（INV-2 / INV-5）：帖子点赞与评论计数仍写 comm_post_stat，
 * 保证热榜、信息流、帖子详情与既有测试口径完全一致。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class PostInteractionCounter implements InteractionCounter {

    private final CommPostStatRepository postStatRepository;

    @Override
    public BizType bizType() {
        return BizType.POST;
    }

    @Override
    public void increaseLike(String bizId, int delta, String operator, Instant now) {
        postStatRepository.increaseLike(bizId, delta, operator, now);
    }

    @Override
    public void increaseComment(String bizId, int delta, String operator, Instant now) {
        postStatRepository.increaseComment(bizId, delta, operator, now);
    }

    @Override
    public Map<String, InteractionCounts> counts(Collection<String> bizIds) {
        Map<String, InteractionCounts> counts = new LinkedHashMap<>();
        if (bizIds == null || bizIds.isEmpty()) {
            return counts;
        }
        for (Map.Entry<String, CommPostStat> entry : postStatRepository.findByPostIds(bizIds).entrySet()) {
            CommPostStat stat = entry.getValue();
            counts.put(entry.getKey(), InteractionCounts.of(
                    stat.getLikeCount() == null ? 0L : stat.getLikeCount(),
                    stat.getCommentCount() == null ? 0L : stat.getCommentCount()));
        }
        return counts;
    }
}

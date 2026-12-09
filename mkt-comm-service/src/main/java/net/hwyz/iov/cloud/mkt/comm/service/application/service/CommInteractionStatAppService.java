package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionCountView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionStatView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounts;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionRegistry;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommLikeRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 互动计数只读服务（MKT-COMM-DSN-CR-007 §19.5）。
 * <p>
 * 供 mkt-cms 批量读取活动互动数，以及手机端展示点赞数/评论数；
 * 空集合短路、去重保序、缺失目标按 0 返回，读路径不触发任何上游调用（INV-3）。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class CommInteractionStatAppService {

    private final InteractionRegistry interactionRegistry;

    private final CommLikeRepository likeRepository;

    private final CommProperties properties;

    /**
     * 批量读取互动计数（服务间只读接口）
     *
     * @param bizType 目标类型（POST / ACTIVITY）
     * @param bizIds  目标标识集合
     * @return 每个目标的计数（缺失按 0）
     */
    public List<CommInteractionCountView> counts(String bizType, Collection<String> bizIds) {
        BizType type = CommGuard.parseEnum(bizType, BizType.class, null, "bizType");
        if (bizIds == null || bizIds.isEmpty()) {
            return List.of();
        }
        List<String> ids = new ArrayList<>(new LinkedHashSet<>(bizIds.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .toList()));
        if (ids.isEmpty()) {
            return List.of();
        }
        int limit = properties.getInteraction().getCountBatchLimit();
        if (ids.size() > limit) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "互动计数批量查询不得超过 " + limit + " 条");
        }
        Map<String, InteractionCounts> counts = interactionRegistry.counter(type).counts(ids);
        List<CommInteractionCountView> views = new ArrayList<>(ids.size());
        for (String id : ids) {
            InteractionCounts item = counts.get(id);
            views.add(CommInteractionCountView.builder()
                    .bizId(id)
                    .likeCount(item == null ? 0L : item.getLikeCount())
                    .commentCount(item == null ? 0L : item.getCommentCount())
                    .build());
        }
        return views;
    }

    /**
     * 单目标计数与互动状态（手机端展示）
     *
     * @param viewer  当前用户（可空）
     * @param bizType 目标类型（缺省 POST）
     * @param bizId   目标标识
     * @return 计数视图
     */
    public CommInteractionStatView stat(String viewer, BizType bizType, String bizId) {
        BizType type = bizType == null ? BizType.POST : bizType;
        String targetId = CommGuard.requireText(bizId, "目标标识", 64);
        InteractionCounts counts = interactionRegistry.counter(type)
                .counts(List.of(targetId)).getOrDefault(targetId, InteractionCounts.of(0L, 0L));
        boolean liked = StringUtils.hasText(viewer) && likeRepository.exists(viewer,
                TargetType.valueOf(type.name()), targetId);
        // 读路径不调用 mkt-cms：活动目标只返回缓存快照，缺失/过期返回 null（客户端按未知处理）
        InteractionTarget snapshot = interactionRegistry.target(type).snapshot(targetId).orElse(null);
        return CommInteractionStatView.builder()
                .bizType(type.name())
                .bizId(targetId)
                .likeCount(counts.getLikeCount())
                .commentCount(counts.getCommentCount())
                .liked(liked)
                .commentable(snapshot == null ? null : snapshot.isCommentable())
                .likeable(snapshot == null ? null : snapshot.isLikeable())
                .build();
    }
}

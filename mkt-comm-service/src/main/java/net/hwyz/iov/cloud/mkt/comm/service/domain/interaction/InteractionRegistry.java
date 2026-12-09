package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 互动策略注册表（按 {@code bizType} 分派，取代 if/else 二元分支）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.4：启动期对枚举做完整性断言（缺少任一实现即启动失败），
 * 避免运行期静默缺失导致某类目标的计数/审核/通知静默降级。
 *
 * @author hwyz_leo
 */
public class InteractionRegistry {

    private final Map<BizType, InteractionTargetGateway> targets = new EnumMap<>(BizType.class);

    private final Map<BizType, InteractionCounter> counters = new EnumMap<>(BizType.class);

    private final Map<BizType, CommentReviewPolicy> reviewPolicies = new EnumMap<>(BizType.class);

    private final Map<BizType, InteractionNotificationPolicy> notificationPolicies =
            new EnumMap<>(BizType.class);

    public InteractionRegistry(List<InteractionTargetGateway> targetGateways,
                               List<InteractionCounter> counters,
                               List<CommentReviewPolicy> reviewPolicies,
                               List<InteractionNotificationPolicy> notificationPolicies) {
        targetGateways.forEach(gateway -> this.targets.put(gateway.bizType(), gateway));
        counters.forEach(counter -> this.counters.put(counter.bizType(), counter));
        reviewPolicies.forEach(policy -> this.reviewPolicies.put(policy.bizType(), policy));
        notificationPolicies.forEach(policy -> this.notificationPolicies.put(policy.bizType(), policy));
        for (BizType bizType : BizType.values()) {
            requirePresent(bizType, this.targets, "InteractionTargetGateway");
            requirePresent(bizType, this.counters, "InteractionCounter");
            requirePresent(bizType, this.reviewPolicies, "CommentReviewPolicy");
            requirePresent(bizType, this.notificationPolicies, "InteractionNotificationPolicy");
        }
    }

    /**
     * 目标网关
     *
     * @param bizType 目标类型
     * @return 目标网关
     */
    public InteractionTargetGateway target(BizType bizType) {
        return targets.get(requireBizType(bizType));
    }

    /**
     * 计数端口
     *
     * @param bizType 目标类型
     * @return 计数端口
     */
    public InteractionCounter counter(BizType bizType) {
        return counters.get(requireBizType(bizType));
    }

    /**
     * 评论审核策略
     *
     * @param bizType 目标类型
     * @return 审核策略
     */
    public CommentReviewPolicy reviewPolicy(BizType bizType) {
        return reviewPolicies.get(requireBizType(bizType));
    }

    /**
     * 通知策略
     *
     * @param bizType 目标类型
     * @return 通知策略
     */
    public InteractionNotificationPolicy notificationPolicy(BizType bizType) {
        return notificationPolicies.get(requireBizType(bizType));
    }

    private BizType requireBizType(BizType bizType) {
        if (bizType == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "互动目标类型不能为空");
        }
        return bizType;
    }

    private void requirePresent(BizType bizType, Map<BizType, ?> registry, String component) {
        if (!registry.containsKey(bizType)) {
            throw new IllegalStateException("互动策略缺失: bizType=" + bizType + ", component=" + component);
        }
    }
}

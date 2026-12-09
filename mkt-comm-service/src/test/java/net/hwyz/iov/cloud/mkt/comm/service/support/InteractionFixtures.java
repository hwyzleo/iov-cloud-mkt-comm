package net.hwyz.iov.cloud.mkt.comm.service.support;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.ActivityCommentReviewPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounter;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionCounts;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionRegistry;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTargetGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.OwnerlessInteractionNotificationPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.PostCommentReviewPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.PostInteractionNotificationPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.interaction.PostInteractionCounter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.interaction.PostInteractionTargetGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostStatRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 互动策略注册表测试夹具（MKT-COMM-DSN-CR-007）。
 * <p>
 * 帖子侧使用真实实现（委托既有仓储端口）以保证回归口径；活动侧使用内存桩，
 * 便于在单元测试中断言计数回写、开关矩阵与上游失败语义。
 *
 * @author hwyz_leo
 */
public final class InteractionFixtures {

    private InteractionFixtures() {
    }

    /**
     * 组装注册表
     *
     * @param postRepository 帖子仓储
     * @param postStatRepository 帖子统计仓储
     * @param groupPolicy    群组策略
     * @param activityGateway 活动目标网关桩
     * @param activityCounter 活动计数桩
     * @param autoPass       活动评论机审直通开关
     * @return 注册表
     */
    public static InteractionRegistry registry(CommPostRepository postRepository,
                                               CommPostStatRepository postStatRepository,
                                               CommGroupPolicy groupPolicy,
                                               ActivityGatewayStub activityGateway,
                                               InMemoryCounter activityCounter,
                                               boolean autoPass) {
        return new InteractionRegistry(
                List.of(new PostInteractionTargetGateway(postRepository, groupPolicy), activityGateway),
                List.of(new PostInteractionCounter(postStatRepository), activityCounter),
                List.of(new PostCommentReviewPolicy(), new ActivityCommentReviewPolicy(autoPass)),
                List.of(new PostInteractionNotificationPolicy(),
                        new OwnerlessInteractionNotificationPolicy()));
    }

    /**
     * 活动目标网关桩（默认：存在、可互动、评论与点赞均开启、无作者）
     */
    public static class ActivityGatewayStub implements InteractionTargetGateway {

        private InteractionTarget target = InteractionTarget.of(BizType.ACTIVITY, "ca_1", null, true, true);

        private RuntimeException failure;

        public ActivityGatewayStub withTarget(InteractionTarget value) {
            this.target = value;
            return this;
        }

        public ActivityGatewayStub withFailure(RuntimeException value) {
            this.failure = value;
            return this;
        }

        @Override
        public BizType bizType() {
            return BizType.ACTIVITY;
        }

        @Override
        public InteractionTarget validate(String bizId, String userId, net.hwyz.iov.cloud.mkt.comm.service
                .domain.interaction.InteractionAction action) {
            if (failure != null) {
                throw failure;
            }
            return target;
        }

        @Override
        public String ownerId(String bizId) {
            return target == null ? null : target.getOwnerId();
        }

        @Override
        public void requireReadable(String bizId) {
            // 读路径不校验上游（与真实实现一致）
        }

        @Override
        public Optional<InteractionTarget> snapshot(String bizId) {
            return Optional.ofNullable(target);
        }
    }

    /**
     * 活动计数桩（内存计数，便于断言增减）
     */
    public static class InMemoryCounter implements InteractionCounter {

        private final Map<String, long[]> counts = new LinkedHashMap<>();

        @Override
        public BizType bizType() {
            return BizType.ACTIVITY;
        }

        @Override
        public void increaseLike(String bizId, int delta, String operator, Instant now) {
            counts.computeIfAbsent(bizId, key -> new long[2])[0] += delta;
        }

        @Override
        public void increaseComment(String bizId, int delta, String operator, Instant now) {
            counts.computeIfAbsent(bizId, key -> new long[2])[1] += delta;
        }

        @Override
        public Map<String, InteractionCounts> counts(Collection<String> bizIds) {
            Map<String, InteractionCounts> result = new LinkedHashMap<>();
            for (String bizId : bizIds) {
                long[] value = counts.get(bizId);
                result.put(bizId, InteractionCounts.of(value == null ? 0L : value[0],
                        value == null ? 0L : value[1]));
            }
            return result;
        }

        /**
         * 读取点赞数
         *
         * @param bizId 目标标识
         * @return 点赞数
         */
        public long likeCount(String bizId) {
            long[] value = counts.get(bizId);
            return value == null ? 0L : value[0];
        }

        /**
         * 读取评论数
         *
         * @param bizId 目标标识
         * @return 评论数
         */
        public long commentCount(String bizId) {
            long[] value = counts.get(bizId);
            return value == null ? 0L : value[1];
        }
    }
}

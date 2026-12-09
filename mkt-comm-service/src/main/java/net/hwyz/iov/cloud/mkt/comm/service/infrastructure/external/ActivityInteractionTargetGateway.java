package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionAction;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTargetGateway;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 活动互动目标网关（mkt-cms 只读接口 + 正向短缓存）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5：
 * <ul>
 *   <li>活动不存在 → {@code 104030}；已下线/未开始/已结束/开关关闭 → {@code 104031}；</li>
 *   <li>上游超时/异常/降级 → {@code 104017}，<b>fail-closed</b>（禁止 fail-open）；</li>
 *   <li>活动无作者：{@link #ownerId(String)} 恒返回 {@code null}，不触发任何上游调用；</li>
 *   <li>读路径：{@link #requireReadable(String)} 为空操作，{@link #snapshot(String)} 只读本地缓存，
 *       保证活动下线后历史评论仍可只读（INV-3）。</li>
 * </ul>
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ActivityInteractionTargetGateway implements InteractionTargetGateway {

    private final CmsActivityTargetClient targetClient;

    private final ActivityTargetCache targetCache;

    @Override
    public BizType bizType() {
        return BizType.ACTIVITY;
    }

    @Override
    public InteractionTarget validate(String bizId, String userId, InteractionAction action) {
        CmsActivityTargetResponse cached = targetCache.get(bizId).orElse(null);
        boolean fromCache = cached != null;
        CmsActivityTargetResponse response = fromCache ? cached : fetch(bizId);
        if (!response.existsOrDefault()) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_FOUND,
                    "互动目标不存在: " + bizId);
        }
        if (!response.interactableOrDefault()) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE,
                    "互动目标当前不可互动: " + bizId);
        }
        if (action == InteractionAction.COMMENT && !response.commentableOrDefault()) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE,
                    "互动目标未开启评论: " + bizId);
        }
        if (action == InteractionAction.LIKE && !response.likeableOrDefault()) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_INTERACTABLE,
                    "互动目标未开启点赞: " + bizId);
        }
        if (!fromCache) {
            // 仅缓存已通过校验的正向结果：负向（不存在/不可互动/开关关闭）不缓存
            targetCache.put(bizId, response);
        }
        return InteractionTarget.of(BizType.ACTIVITY, bizId, null,
                response.commentableOrDefault(), response.likeableOrDefault());
    }

    @Override
    public String ownerId(String bizId) {
        // 活动内容归 mkt-cms，comm 侧不存在活动作者；不调用上游（读/写路径均无需归属人）
        return null;
    }

    @Override
    public void requireReadable(String bizId) {
        // 读路径不得调用 mkt-cms：活动下线后历史评论仍可只读
    }

    @Override
    public Optional<InteractionTarget> snapshot(String bizId) {
        return targetCache.get(bizId)
                .map(response -> InteractionTarget.of(BizType.ACTIVITY, bizId, null,
                        response.commentableOrDefault(), response.likeableOrDefault()));
    }

    private CmsActivityTargetResponse fetch(String activityId) {
        CmsActivityTargetResponse response;
        try {
            response = targetClient.getTarget(activityId);
        } catch (RuntimeException exception) {
            log.warn("活动互动目标校验失败（fail-closed）: activityId={}, cause={}",
                    activityId, exception.getMessage());
            throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                    "活动目标校验服务暂不可用，请稍后重试");
        }
        if (response == null) {
            throw new CommException(CommErrorCode.COMM_TARGET_NOT_FOUND,
                    "互动目标不存在: " + activityId);
        }
        return response;
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommNotificationRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 站内通知派发（US-017）。
 * <p>
 * 互动事件在同一事务内落库，保证业务结果与通知一致；不给自己发通知。
 * 设计 §4 的 Kafka 异步化留待后续 CR，本实现不改变通知语义。
 *
 * @author hwyz_leo
 */
public class CommNotificationDispatcher {

    private final CommNotificationRepository notificationRepository;

    private final Clock clock;

    public CommNotificationDispatcher(CommNotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    /**
     * 单接收人通知
     *
     * @param userId  接收人
     * @param actorId 触发人（系统通知为空）
     * @param type    类型
     * @param bizId   业务标识
     * @param content 文案
     */
    public void notify(String userId, String actorId, NotificationType type, String bizId, String content) {
        if (userId == null || userId.isBlank() || userId.equals(actorId)) {
            return;
        }
        notificationRepository.insertBatch(List.of(build(userId, actorId, type, bizId, content)));
    }

    /**
     * 多接收人通知（自动去重、跳过触发人）
     *
     * @param userIds 接收人
     * @param actorId 触发人
     * @param type    类型
     * @param bizId   业务标识
     * @param content 文案
     */
    public void notifyAll(Collection<String> userIds, String actorId, NotificationType type,
                          String bizId, String content) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Set<String> targets = new LinkedHashSet<>(userIds);
        List<CommNotification> notifications = new ArrayList<>();
        for (String userId : targets) {
            if (userId == null || userId.isBlank() || userId.equals(actorId)) {
                continue;
            }
            notifications.add(build(userId, actorId, type, bizId, content));
        }
        if (!notifications.isEmpty()) {
            notificationRepository.insertBatch(notifications);
        }
    }

    private CommNotification build(String userId, String actorId, NotificationType type,
                                   String bizId, String content) {
        return CommNotification.builder()
                .notificationId(CommIdGenerator.notificationId())
                .userId(userId)
                .type(type)
                .bizId(bizId == null ? "" : bizId)
                .actorId(actorId == null ? "" : actorId)
                .content(content == null ? "" : content)
                .read(false)
                .createTime(Instant.now(clock))
                .build();
    }
}

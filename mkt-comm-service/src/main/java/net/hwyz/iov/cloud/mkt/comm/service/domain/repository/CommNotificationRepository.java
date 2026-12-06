package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;

import java.util.Collection;
import java.util.List;

/**
 * 站内通知仓储。
 *
 * @author hwyz_leo
 */
public interface CommNotificationRepository {

    /**
     * 批量写入通知
     *
     * @param notifications 通知列表
     */
    void insertBatch(List<CommNotification> notifications);

    /**
     * 通知列表（物理分页）
     *
     * @param userId     接收人
     * @param unreadOnly 仅未读
     * @param page       页码
     * @param size       页大小
     * @return 分页结果
     */
    CommPage<CommNotification> search(String userId, boolean unreadOnly, int page, int size);

    /**
     * 批量标记已读（仅本人）
     *
     * @param userId          接收人
     * @param notificationIds 通知标识集合
     * @return 影响行数
     */
    int markRead(String userId, Collection<String> notificationIds);

    /**
     * 全部标记已读
     *
     * @param userId 接收人
     * @return 影响行数
     */
    int markAllRead(String userId);

    /**
     * 统计未读数
     *
     * @param userId 接收人
     * @return 未读数
     */
    long countUnread(String userId);
}

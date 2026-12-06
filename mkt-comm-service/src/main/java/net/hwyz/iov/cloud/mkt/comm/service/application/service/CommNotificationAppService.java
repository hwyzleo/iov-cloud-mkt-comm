package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommNotificationReadCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommNotificationView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommNotificationRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

/**
 * 站内通知应用服务（US-017）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommNotificationAppService {

    private final CommNotificationRepository notificationRepository;
    private final CommProperties properties;

    /**
     * 通知列表（物理分页）
     *
     * @param viewer     当前用户
     * @param unreadOnly 仅未读
     * @param page       页码
     * @param size       页大小
     * @return 通知分页
     */
    public CommPageView<CommNotificationView> list(String viewer, Boolean unreadOnly, Integer page, Integer size) {
        String userId = CommGuard.requireUserId(viewer);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommNotification> result = notificationRepository.search(userId,
                Boolean.TRUE.equals(unreadOnly), paging[0], paging[1]);
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toNotificationView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 未读数
     *
     * @param viewer 当前用户
     * @return 未读数
     */
    public long unreadCount(String viewer) {
        return notificationRepository.countUnread(CommGuard.requireUserId(viewer));
    }

    /**
     * 标记已读（按标识 / 全部）
     *
     * @param cmd 已读命令
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int markRead(CommNotificationReadCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        if (cmd.isReadAll()) {
            return notificationRepository.markAllRead(userId);
        }
        return notificationRepository.markRead(userId,
                CommGuard.requireDistinctIds(cmd.getNotificationIds(), "通知标识", 200));
    }
}

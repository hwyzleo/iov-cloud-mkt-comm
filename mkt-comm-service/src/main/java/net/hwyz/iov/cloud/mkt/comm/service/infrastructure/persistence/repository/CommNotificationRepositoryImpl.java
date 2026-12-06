package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommNotificationRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommNotificationMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommNotificationPo;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 站内通知仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommNotificationRepositoryImpl implements CommNotificationRepository {

    private final CommNotificationMapper notificationMapper;

    @Override
    public void insertBatch(List<CommNotification> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            return;
        }
        for (CommNotification notification : notifications) {
            CommNotificationPo po = CommConverter.fromDomain(notification);
            po.setCreateBy("system");
            po.setCreateTime(notification.getCreateTime());
            po.setModifyBy("system");
            po.setModifyTime(notification.getCreateTime());
            notificationMapper.insert(po);
        }
    }

    @Override
    public CommPage<CommNotification> search(String userId, boolean unreadOnly, int page, int size) {
        QueryWrapper<CommNotificationPo> wrapper = new QueryWrapper<CommNotificationPo>()
                .eq("user_id", userId);
        if (unreadOnly) {
            wrapper.eq("is_read", 0);
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<CommNotificationPo> result = notificationMapper.selectPage(new Page<>(page + 1L, size), wrapper);
        return CommPage.<CommNotification>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(page)
                .size(size)
                .build();
    }

    @Override
    public int markRead(String userId, Collection<String> notificationIds) {
        if (notificationIds == null || notificationIds.isEmpty()) {
            return 0;
        }
        UpdateWrapper<CommNotificationPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("user_id", userId)
                .in("notification_id", notificationIds)
                .set("is_read", 1);
        return notificationMapper.update(null, wrapper);
    }

    @Override
    public int markAllRead(String userId) {
        UpdateWrapper<CommNotificationPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("user_id", userId)
                .set("is_read", 1);
        return notificationMapper.update(null, wrapper);
    }

    @Override
    public long countUnread(String userId) {
        return notificationMapper.selectCount(new QueryWrapper<CommNotificationPo>()
                .eq("user_id", userId)
                .eq("is_read", 0));
    }
}

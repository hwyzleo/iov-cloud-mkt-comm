package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;

import java.time.Instant;

/**
 * 站内通知（US-017）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommNotification {

    private Long id;

    private String notificationId;

    private String userId;

    private NotificationType type;

    private String bizId;

    private String actorId;

    private String content;

    private Boolean read;

    private Instant createTime;
}

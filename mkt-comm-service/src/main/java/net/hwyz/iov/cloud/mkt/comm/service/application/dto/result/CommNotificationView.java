package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 站内通知视图（US-017）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommNotificationView {

    private String notificationId;

    private String type;

    private String bizId;

    private String actorId;

    private String content;

    private boolean read;

    private Instant createdAt;
}

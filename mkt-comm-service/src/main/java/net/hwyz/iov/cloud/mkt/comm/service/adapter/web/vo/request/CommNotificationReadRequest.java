package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import lombok.Data;

import java.util.List;

/**
 * 通知已读请求（US-017）。
 *
 * @author hwyz_leo
 */
@Data
public class CommNotificationReadRequest {

    private List<String> notificationIds;

    /**
     * 是否全部标记已读
     */
    private boolean readAll;
}

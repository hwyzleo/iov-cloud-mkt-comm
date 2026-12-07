package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;

import java.time.Instant;

/**
 * 群组加入申请（唯一约束 group_id + user_id 保证幂等）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupJoinRequest {

    private Long id;

    /**
     * 申请业务标识
     */
    private String requestId;

    private String groupId;

    /**
     * 申请人
     */
    private String userId;

    private GroupJoinRequestStatus status;

    private String applyReason;

    /**
     * 处理人
     */
    private String handler;

    private Instant handleTime;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 是否待处理
     *
     * @return 是否待处理
     */
    public boolean pending() {
        return status == GroupJoinRequestStatus.PENDING;
    }
}

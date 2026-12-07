package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 群成员视图（US-030）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupMemberView {

    private String memberId;

    private String userId;

    /**
     * 角色：OWNER / ADMIN / MEMBER
     */
    private String role;

    /**
     * 状态：NORMAL / QUIT / REMOVED
     */
    private String status;

    /**
     * 是否处于群禁言中
     */
    private boolean muted;

    private Instant mutedUntil;

    private Instant joinedAt;
}

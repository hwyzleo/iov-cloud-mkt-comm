package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;

import java.time.Instant;

/**
 * 群成员（唯一约束 group_id + user_id 保证幂等）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupMember {

    private Long id;

    /**
     * 成员业务标识
     */
    private String memberId;

    private String groupId;

    private String userId;

    private GroupMemberRole role;

    private GroupMemberStatus status;

    /**
     * 群禁言截止时间（UTC）；为空表示未被禁言，到期自动失效
     */
    private Instant mutedUntil;

    private Instant joinedAt;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 是否在群
     *
     * @return 是否在群
     */
    public boolean active() {
        return status == GroupMemberStatus.NORMAL;
    }

    /**
     * 是否具备管理权限
     *
     * @return 是否有管理权限
     */
    public boolean manager() {
        return active() && role != null && role.manager();
    }

    /**
     * 是否处于群禁言中
     *
     * @param now 当前时间
     * @return 是否禁言
     */
    public boolean muted(Instant now) {
        return mutedUntil != null && mutedUntil.isAfter(now);
    }
}

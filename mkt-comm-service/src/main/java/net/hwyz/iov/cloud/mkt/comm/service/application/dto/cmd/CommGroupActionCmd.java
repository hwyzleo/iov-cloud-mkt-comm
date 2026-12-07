package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 群组动作命令（加入 / 退出 / 成员管理 / 申请审批 / 转让 / 解散）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupActionCmd {

    private String groupId;

    /**
     * 目标用户（踢人 / 禁言 / 任命 / 转让）
     */
    private String targetUserId;

    /**
     * 加入申请标识（审批）
     */
    private String requestId;

    /**
     * 审批结论（true 通过 / false 拒绝）
     */
    private Boolean approved;

    /**
     * 申请理由 / 拒绝原因
     */
    private String reason;

    /**
     * 群禁言时长（分钟）
     */
    private Integer durationMinutes;

    /**
     * 当前操作人
     */
    private String operator;
}

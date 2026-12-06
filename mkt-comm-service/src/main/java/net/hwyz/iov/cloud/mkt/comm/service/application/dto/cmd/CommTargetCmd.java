package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;

/**
 * 互动目标命令（点赞 / 取消点赞 / 举报）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommTargetCmd {

    private TargetType targetType;

    private String targetId;

    private String reason;

    private String operator;
}

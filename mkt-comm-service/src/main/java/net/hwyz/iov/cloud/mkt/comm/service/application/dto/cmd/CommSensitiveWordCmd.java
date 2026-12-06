package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;

/**
 * 敏感词维护命令（US-025）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommSensitiveWordCmd {

    private String word;

    private String category;

    private SensitiveLevel level;

    private EnabledStatus status;

    private String operator;
}

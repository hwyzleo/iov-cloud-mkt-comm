package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;

import java.time.Instant;

/**
 * 敏感词（US-025）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommSensitiveWord {

    private Long id;

    private String word;

    private String category;

    private SensitiveLevel level;

    private EnabledStatus status;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 是否生效
     *
     * @return 是否生效
     */
    public boolean enabled() {
        return status == EnabledStatus.ENABLED;
    }
}

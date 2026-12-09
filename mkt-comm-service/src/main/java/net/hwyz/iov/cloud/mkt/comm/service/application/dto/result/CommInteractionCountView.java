package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 互动目标计数（服务间批量查询结果，MKT-COMM-DSN-CR-007 §19.5.1）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommInteractionCountView {

    private String bizId;

    private long likeCount;

    private long commentCount;
}

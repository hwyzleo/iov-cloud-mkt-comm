package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 批量审核结果视图（US-019）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommBatchReviewView {

    private int success;

    private int failed;

    /**
     * 失败目标标识（已处理 / 不存在）
     */
    private List<String> failures;
}

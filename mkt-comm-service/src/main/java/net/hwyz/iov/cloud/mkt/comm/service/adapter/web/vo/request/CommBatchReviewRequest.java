package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量审核请求（US-019）。
 *
 * @author hwyz_leo
 */
@Data
public class CommBatchReviewRequest {

    @NotEmpty(message = "帖子标识不能为空")
    private List<String> postIds;

    @NotNull(message = "审核结论不能为空")
    private Boolean approved;

    private String reason;
}

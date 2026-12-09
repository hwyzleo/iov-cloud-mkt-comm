package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 评论批量审核请求（MKT-COMM-DSN-CR-007 §19.5.3）。
 *
 * @author hwyz_leo
 */
@Data
public class CommCommentBatchReviewRequest {

    @NotEmpty(message = "评论标识不能为空")
    private List<String> commentIds;

    @NotNull(message = "审核结论不能为空")
    private Boolean approved;

    private String reason;
}

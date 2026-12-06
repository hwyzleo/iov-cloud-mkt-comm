package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 话题置顶请求（US-024）。
 *
 * @author hwyz_leo
 */
@Data
public class CommTopicTopRequest {

    @NotNull(message = "置顶标志不能为空")
    private Boolean top;
}

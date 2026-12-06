package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 举报处理请求（US-021）。
 *
 * @author hwyz_leo
 */
@Data
public class CommHandleReportRequest {

    /**
     * 处理结果：OFFLINE 下架内容 / IGNORE 忽略
     */
    @NotBlank(message = "处理结果不能为空")
    private String handleResult;

    private String handleRemark;
}

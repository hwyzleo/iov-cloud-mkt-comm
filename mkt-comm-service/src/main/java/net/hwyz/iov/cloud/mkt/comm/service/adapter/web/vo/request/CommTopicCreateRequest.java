package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 话题创建请求（US-024）。
 *
 * @author hwyz_leo
 */
@Data
public class CommTopicCreateRequest {

    @NotBlank(message = "话题名称不能为空")
    private String name;

    private String description;

    private String icon;

    private Boolean top;

    private String status;
}

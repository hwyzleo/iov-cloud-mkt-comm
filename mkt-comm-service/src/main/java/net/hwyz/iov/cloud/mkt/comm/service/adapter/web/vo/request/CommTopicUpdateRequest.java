package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import lombok.Data;

/**
 * 话题编辑请求（US-024）。
 *
 * @author hwyz_leo
 */
@Data
public class CommTopicUpdateRequest {

    private String name;

    private String description;

    private String icon;

    private Boolean top;

    private String status;
}

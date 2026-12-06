package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import lombok.Data;

import java.util.List;

/**
 * 发帖 / 转发请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommPostCreateRequest {

    /**
     * 正文（≤500 字，可空：仅图片或纯转发）
     */
    private String content;

    /**
     * 图片访问地址（EDD-OSS accessUrl）
     */
    private List<String> images;
}

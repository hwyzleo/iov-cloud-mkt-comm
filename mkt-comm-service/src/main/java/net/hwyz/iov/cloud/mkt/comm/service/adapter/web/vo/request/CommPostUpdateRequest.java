package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import lombok.Data;

import java.util.List;

/**
 * 编辑帖子请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommPostUpdateRequest {

    private String content;

    private List<String> images;
}

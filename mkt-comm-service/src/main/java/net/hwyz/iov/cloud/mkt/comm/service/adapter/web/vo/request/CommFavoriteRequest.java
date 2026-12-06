package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 收藏请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommFavoriteRequest {

    @NotBlank(message = "帖子标识不能为空")
    private String postId;
}

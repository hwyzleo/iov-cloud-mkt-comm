package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 评论 / 楼中楼回复请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommCommentCreateRequest {

    @NotBlank(message = "帖子标识不能为空")
    private String postId;

    @NotBlank(message = "评论内容不能为空")
    private String content;

    /**
     * 被回复评论标识（楼中楼；一级评论为空）
     */
    private String parentId;
}

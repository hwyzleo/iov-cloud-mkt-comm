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

    /**
     * 互动目标类型（可空，缺省 POST；MKT-COMM-DSN-CR-007）
     */
    private String bizType;

    /**
     * 互动目标业务标识（可空，缺省取 postId）
     */
    private String bizId;

    /**
     * 【兼容】帖子标识；与 bizId 二选一（两者同时传且不一致返回参数错误）
     */
    private String postId;

    @NotBlank(message = "评论内容不能为空")
    private String content;

    /**
     * 被回复评论标识（楼中楼；一级评论为空）
     */
    private String parentId;
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评论 / 楼中楼回复命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCommentCmd {

    private String postId;

    private String content;

    /**
     * 被回复评论标识（楼中楼；一级评论为空）
     */
    private String parentId;

    private String operator;
}

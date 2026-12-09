package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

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

    /**
     * 互动目标类型（缺省 POST，MKT-COMM-DSN-CR-007）
     */
    private BizType bizType;

    /**
     * 互动目标业务标识（缺省取 postId）
     */
    private String bizId;

    /**
     * 【兼容】帖子标识；设置时等价于 bizType=POST + bizId=postId
     */
    private String postId;

    private String content;

    /**
     * 被回复评论标识（楼中楼；一级评论为空）
     */
    private String parentId;

    private String operator;
}

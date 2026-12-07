package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 发帖 / 编辑帖子 / 转发命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommPostCmd {

    private String postId;

    private String content;

    private List<String> images;

    /**
     * 转发原帖标识（转发时必填）
     */
    private String repostOfPostId;

    /**
     * 群组标识（群内发帖时必填，MKT-COMM-DSN-CR-002 US-031）
     */
    private String groupId;

    /**
     * 当前登录用户（作者）
     */
    private String operator;
}

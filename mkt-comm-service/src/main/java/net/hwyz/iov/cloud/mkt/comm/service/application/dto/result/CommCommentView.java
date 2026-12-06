package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 评论视图（楼中楼）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCommentView {

    private String commentId;

    private String postId;

    private String userId;

    private String content;

    private String rootId;

    private String parentId;

    private String replyToUserId;

    private long likeCount;

    private String status;

    private boolean liked;

    private long replyCount;

    private Instant createdAt;
}

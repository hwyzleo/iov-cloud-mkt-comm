package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;

/**
 * 评论检索条件（物理分页下沉）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCommentQuery {

    private String postId;

    /**
     * 根评论标识；"0" 表示只要一级评论
     */
    private String rootId;

    private CommentStatus status;

    private String keyword;

    private int page;

    private int size;
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;

/**
 * 评论检索条件（物理分页下沉）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.3：互动目标统一用 {@code bizType + bizId} 表达；
 * {@code postId} 仅为过渡期兼容字段（设置时等价于 {@code bizType=POST, bizId=postId}）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCommentQuery {

    /**
     * 互动目标类型（缺省 POST）
     */
    private BizType bizType;

    /**
     * 互动目标业务标识
     */
    private String bizId;

    /**
     * 【废弃·保留一版】帖子标识；设置时折算为 {@code bizType=POST, bizId=postId}
     */
    private String postId;

    /**
     * 根评论标识；"0" 表示只要一级评论
     */
    private String rootId;

    private CommentStatus status;

    /**
     * 本人待审可见：设置后（且未显式指定 status）返回「VISIBLE + 本人 PENDING」
     */
    private String includePendingForUser;

    private String keyword;

    private int page;

    private int size;
}

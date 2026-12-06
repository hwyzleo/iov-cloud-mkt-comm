package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import net.hwyz.iov.cloud.framework.mysql.typehandler.UtcInstantTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.io.Serializable;
import java.time.Instant;

/**
 * 社区评论持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName("comm_comment")
public class CommCommentPo implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("comment_id")
    private String commentId;

    @TableField("post_id")
    private String postId;

    @TableField("user_id")
    private String userId;

    @TableField("content")
    private String content;

    @TableField("root_id")
    private String rootId;

    @TableField("parent_id")
    private String parentId;

    @TableField("reply_to_user_id")
    private String replyToUserId;

    @TableField("like_count")
    private Long likeCount;

    @TableField("status")
    private String status;

    @TableField("sensitive_hit")
    private Integer sensitiveHit;

    @TableField("pre_offline_status")
    private String preOfflineStatus;

    @TableField("create_by")
    private String createBy;

    @TableField(value = "create_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createTime;

    @TableField("modify_by")
    private String modifyBy;

    @TableField(value = "modify_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant modifyTime;
}

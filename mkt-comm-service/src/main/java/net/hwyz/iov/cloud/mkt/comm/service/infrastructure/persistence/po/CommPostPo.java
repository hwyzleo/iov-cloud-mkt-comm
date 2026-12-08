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
 * 社区帖子持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName("comm_post")
public class CommPostPo implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("post_id")
    private String postId;

    @TableField("user_id")
    private String userId;

    @TableField("content")
    private String content;

    @TableField("repost_of_post_id")
    private String repostOfPostId;

    @TableField("group_id")
    private String groupId;

    @TableField("group_pinned")
    private Integer groupPinned;

    @TableField("status")
    private String status;

    @TableField("source")
    private String source;

    @TableField("pre_offline_status")
    private String preOfflineStatus;

    @TableField("sensitive_hit")
    private Integer sensitiveHit;

    @TableField("review_user")
    private String reviewUser;

    @TableField(value = "review_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant reviewTime;

    @TableField("reject_reason")
    private String rejectReason;

    @TableField("create_by")
    private String createBy;

    @TableField(value = "create_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createTime;

    @TableField("modify_by")
    private String modifyBy;

    @TableField(value = "modify_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant modifyTime;
}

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
 * 社区群组持久化对象。
 *
 * @author hwyz_leo
 */
@Data
@TableName("comm_group")
public class CommGroupPo implements Serializable {

    private static final long serialVersionUID = 1L;
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("group_id")
    private String groupId;

    @TableField("name")
    private String name;

    @TableField("group_type")
    private String groupType;

    @TableField("vehicle_series_id")
    private String vehicleSeriesId;

    @TableField("description")
    private String description;

    @TableField("avatar")
    private String avatar;

    @TableField("join_mode")
    private String joinMode;

    @TableField("member_limit")
    private Integer memberLimit;

    @TableField("member_count")
    private Integer memberCount;

    @TableField("owner_id")
    private String ownerId;

    @TableField("status")
    private String status;

    @TableField("create_by")
    private String createBy;

    @TableField(value = "create_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant createTime;

    @TableField("modify_by")
    private String modifyBy;

    @TableField(value = "modify_time", jdbcType = JdbcType.TIMESTAMP, typeHandler = UtcInstantTypeHandler.class)
    private Instant modifyTime;
}

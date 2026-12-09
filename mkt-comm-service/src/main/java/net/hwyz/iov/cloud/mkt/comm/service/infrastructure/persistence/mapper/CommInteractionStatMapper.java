package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommInteractionStatPo;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;

/**
 * 通用互动目标统计 Mapper（MKT-COMM-DSN-CR-007）。
 * <p>
 * 计数增减在数据库侧原子完成，减量以 {@code GREATEST(...,0)} 兜底，杜绝负值与读改写竞态。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommInteractionStatMapper extends BaseMapper<CommInteractionStatPo> {

    /**
     * 确保统计行存在（幂等，不覆盖已有计数）
     *
     * @param bizType  目标类型
     * @param bizId    目标标识
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    @Insert("INSERT INTO comm_interaction_stat"
            + " (biz_type, biz_id, like_count, comment_count, create_by, create_time, modify_by, modify_time)"
            + " VALUES (#{bizType}, #{bizId}, 0, 0, #{operator}, #{now}, #{operator}, #{now})"
            + " ON DUPLICATE KEY UPDATE modify_time = modify_time")
    int ensure(@Param("bizType") String bizType, @Param("bizId") String bizId,
               @Param("operator") String operator, @Param("now") Instant now);

    /**
     * 点赞数原子回写（不小于 0）
     *
     * @param bizType  目标类型
     * @param bizId    目标标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    @Update("UPDATE comm_interaction_stat SET like_count = GREATEST(like_count + #{delta}, 0),"
            + " modify_by = #{operator}, modify_time = #{now}"
            + " WHERE biz_type = #{bizType} AND biz_id = #{bizId}")
    int increaseLike(@Param("bizType") String bizType, @Param("bizId") String bizId,
                     @Param("delta") int delta, @Param("operator") String operator,
                     @Param("now") Instant now);

    /**
     * 可见评论数原子回写（不小于 0）
     *
     * @param bizType  目标类型
     * @param bizId    目标标识
     * @param delta    增量
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    @Update("UPDATE comm_interaction_stat SET comment_count = GREATEST(comment_count + #{delta}, 0),"
            + " modify_by = #{operator}, modify_time = #{now}"
            + " WHERE biz_type = #{bizType} AND biz_id = #{bizId}")
    int increaseComment(@Param("bizType") String bizType, @Param("bizId") String bizId,
                        @Param("delta") int delta, @Param("operator") String operator,
                        @Param("now") Instant now);
}

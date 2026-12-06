package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * CommPost Mapper。
 * <p>
 * 用户检索（US-014）需要按 userId 去重分页，使用数据库侧 GROUP BY + LIMIT 实现，
 * 不拉取明细后在内存去重。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommPostMapper extends BaseMapper<CommPostPo> {

    /**
     * 统计匹配用户数
     *
     * @param keyword 用户标识关键词
     * @return 匹配用户数
     */
    @Select("SELECT COUNT(DISTINCT user_id) FROM comm_post WHERE status = 'PUBLISHED'"
            + " AND user_id LIKE CONCAT('%', #{keyword}, '%')")
    long countMatchedUsers(@Param("keyword") String keyword);

    /**
     * 用户标识去重分页检索
     *
     * @param keyword 用户标识关键词
     * @param offset  偏移量
     * @param size    页大小
     * @return 用户标识列表
     */
    @Select("SELECT DISTINCT user_id FROM comm_post WHERE status = 'PUBLISHED'"
            + " AND user_id LIKE CONCAT('%', #{keyword}, '%')"
            + " ORDER BY user_id LIMIT #{offset}, #{size}")
    List<String> searchUserIds(@Param("keyword") String keyword,
                              @Param("offset") int offset,
                              @Param("size") int size);
}

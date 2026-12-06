package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommCommentPo;
import org.apache.ibatis.annotations.Mapper;

/**
 * CommComment Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommCommentMapper extends BaseMapper<CommCommentPo> {
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommTopicPo;
import org.apache.ibatis.annotations.Mapper;

/**
 * CommTopic Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommTopicMapper extends BaseMapper<CommTopicPo> {
}

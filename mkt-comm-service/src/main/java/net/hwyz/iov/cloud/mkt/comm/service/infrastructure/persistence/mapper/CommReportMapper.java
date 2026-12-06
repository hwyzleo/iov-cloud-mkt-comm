package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommReportPo;
import org.apache.ibatis.annotations.Mapper;

/**
 * CommReport Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommReportMapper extends BaseMapper<CommReportPo> {
}

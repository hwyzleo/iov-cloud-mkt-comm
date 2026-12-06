package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommNotificationPo;
import org.apache.ibatis.annotations.Mapper;

/**
 * CommNotification Mapper。
 *
 * @author hwyz_leo
 */
@Mapper
public interface CommNotificationMapper extends BaseMapper<CommNotificationPo> {
}

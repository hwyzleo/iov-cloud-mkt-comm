package net.hwyz.iov.cloud.mkt.comm.service.domain.gateway;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommVehicleSeries;

import java.util.Optional;

/**
 * 车系主数据只读网关（EDD-MDM）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.1：车友群绑定车系车型经 Feign 只读引用 EDD-MDM，
 * 仅使用其 ID 与展示名，不复制主数据。
 *
 * @author hwyz_leo
 */
public interface CommVehicleSeriesGateway {

    /**
     * 按车系 code 查询主数据
     *
     * @param seriesId 车系 code
     * @return 车系（不存在返回空）
     * @throws net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException 主数据服务不可用
     *         （104017，不返回部分数据）
     */
    Optional<CommVehicleSeries> findSeries(String seriesId);
}

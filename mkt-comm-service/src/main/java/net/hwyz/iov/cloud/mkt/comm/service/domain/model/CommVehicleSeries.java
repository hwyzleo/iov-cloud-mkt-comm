package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 车系主数据引用（EDD-MDM 只读投影：仅 ID 与展示名，不复制主数据）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommVehicleSeries {

    /**
     * 车系 code（EDD-MDM 业务主键）
     */
    private String seriesId;

    /**
     * 车系展示名
     */
    private String name;
}

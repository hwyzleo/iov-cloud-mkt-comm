package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po;

import lombok.Data;

/**
 * 看板趋势分组查询结果载体（非表实体）。
 *
 * @author hwyz_leo
 */
@Data
public class CommPeriodCountPo {

    /**
     * 聚合周期标签
     */
    private String period;

    /**
     * 周期内计数
     */
    private Long total;
}

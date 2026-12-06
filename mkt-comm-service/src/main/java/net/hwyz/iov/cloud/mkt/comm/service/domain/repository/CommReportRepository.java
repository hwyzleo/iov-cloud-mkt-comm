package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReportQuery;

import java.time.Instant;
import java.util.Optional;

/**
 * 举报仓储。
 *
 * @author hwyz_leo
 */
public interface CommReportRepository {

    /**
     * 幂等写入举报（同用户同目标唯一）
     *
     * @param reportId   举报标识
     * @param userId     举报人
     * @param targetType 目标类型
     * @param targetId   目标标识
     * @param reason     原因
     * @param operator   操作人
     * @param now        服务端时间
     * @return true=新建；false=已存在（重复举报）
     */
    boolean insertIgnore(String reportId, String userId, TargetType targetType, String targetId,
                         String reason, String operator, Instant now);

    /**
     * 按举报标识查询
     *
     * @param reportId 举报标识
     * @return 举报
     */
    Optional<CommReport> findByReportId(String reportId);

    /**
     * 举报检索（物理分页）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommReport> search(CommReportQuery query);

    /**
     * 处理举报（CAS 状态）
     *
     * @param reportId 举报标识
     * @param result   处理结果
     * @param remark   备注
     * @param handler  处理人
     * @param now      服务端时间
     * @return 影响行数
     */
    int handle(String reportId, ReportHandleResult result, String remark, String handler, Instant now);
}

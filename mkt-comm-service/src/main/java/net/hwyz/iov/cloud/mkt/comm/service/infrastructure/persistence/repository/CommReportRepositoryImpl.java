package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReportQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommReportRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommReportMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommReportPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 举报仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommReportRepositoryImpl implements CommReportRepository {

    private final CommReportMapper reportMapper;

    @Override
    public boolean insertIgnore(String reportId, String userId, TargetType targetType, String targetId,
                                String reason, String operator, Instant now) {
        CommReportPo po = new CommReportPo();
        po.setReportId(reportId);
        po.setUserId(userId);
        po.setTargetType(targetType.name());
        po.setTargetId(targetId);
        po.setReason(reason);
        po.setStatus(ReportStatus.PENDING.name());
        po.setCreateBy(operator);
        po.setCreateTime(now);
        po.setModifyBy(operator);
        po.setModifyTime(now);
        try {
            reportMapper.insert(po);
            return true;
        } catch (DuplicateKeyException exception) {
            return false;
        }
    }

    @Override
    public Optional<CommReport> findByReportId(String reportId) {
        return Optional.ofNullable(reportMapper.selectOne(new QueryWrapper<CommReportPo>()
                        .eq("report_id", reportId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public CommPage<CommReport> search(CommReportQuery query) {
        QueryWrapper<CommReportPo> wrapper = new QueryWrapper<>();
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        if (query.getTargetType() != null) {
            wrapper.eq("target_type", query.getTargetType().name());
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<CommReportPo> result = reportMapper.selectPage(new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommReport>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public int handle(String reportId, ReportHandleResult result, String remark, String handler, Instant now) {
        UpdateWrapper<CommReportPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("report_id", reportId)
                .eq("status", ReportStatus.PENDING.name())
                .set("status", ReportStatus.HANDLED.name())
                .set("handle_result", result.name())
                .set("handle_remark", remark)
                .set("handler", handler)
                .set("handle_time", now)
                .set("modify_by", handler)
                .set("modify_time", now);
        return reportMapper.update(null, wrapper);
    }
}

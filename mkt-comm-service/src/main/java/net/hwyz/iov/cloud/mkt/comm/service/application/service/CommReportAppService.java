package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReportCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommReportView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReportQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommCommentRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommReportRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * 社区举报应用服务（US-015 / US-021）。
 * <p>
 * 举报记录进入运营处理队列；处理结果为下架内容或忽略，并向举报人回执。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommReportAppService {

    private final CommReportRepository reportRepository;
    private final CommPostRepository postRepository;
    private final CommCommentRepository commentRepository;
    private final CommBlockRepository blockRepository;
    private final CommBanPolicy banPolicy;
    private final CommNotificationDispatcher notificationDispatcher;
    private final CommPostAppService postAppService;
    private final CommCommentAppService commentAppService;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 提交举报（US-015）
     *
     * @param cmd 举报命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void report(CommReportCmd cmd) {
        String userId = CommGuard.requireUserId(cmd.getOperator());
        banPolicy.requireCanInteract(userId);
        if (cmd.getTargetType() == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "举报目标类型不能为空");
        }
        String targetId = CommGuard.requireText(cmd.getTargetId(), "举报目标标识", 64);
        String reason = CommGuard.requireText(cmd.getReason(), "举报原因", 255);
        String ownerId = ownerOf(cmd.getTargetType(), targetId);
        if (blockRepository.existsEither(userId, ownerId)) {
            throw new CommException(CommErrorCode.COMM_BLOCKED, "存在拉黑关系，不能举报");
        }
        Instant now = Instant.now(commClock);
        boolean created = reportRepository.insertIgnore(CommIdGenerator.reportId(), userId,
                cmd.getTargetType(), targetId, reason, userId, now);
        if (!created) {
            throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION, "你已举报过该内容");
        }
        log.info("社区举报提交: userId={}, targetType={}, targetId={}", userId, cmd.getTargetType(), targetId);
    }

    /**
     * 举报列表（US-021：物理分页）
     *
     * @param status     状态（可空）
     * @param targetType 目标类型（可空）
     * @param page       页码
     * @param size       页大小
     * @return 举报分页
     */
    public CommPageView<CommReportView> list(ReportStatus status, TargetType targetType,
                                             Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommReport> result = reportRepository.search(CommReportQuery.builder()
                .status(status)
                .targetType(targetType)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toReportView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 处理举报（US-021）
     *
     * @param cmd 处理命令
     */
    @Transactional(rollbackFor = Exception.class)
    public void handle(CommReportCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String reportId = CommGuard.requireText(cmd.getReportId(), "举报标识", 64);
        ReportHandleResult result = cmd.getHandleResult();
        if (result == null) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "处理结果不能为空");
        }
        CommReport report = reportRepository.findByReportId(reportId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_REPORT_NOT_FOUND,
                        "举报记录不存在: " + reportId));
        if (!report.pending()) {
            throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION, "该举报已处理");
        }
        Instant now = Instant.now(commClock);
        if (reportRepository.handle(reportId, result,
                CommGuard.optionalText(cmd.getHandleRemark(), "处理备注", 255), operator, now) == 0) {
            throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION, "该举报已处理");
        }
        if (result == ReportHandleResult.OFFLINE) {
            offlineTarget(report, operator);
        }
        notificationDispatcher.notify(report.getUserId(), operator, NotificationType.REPORT_RESULT,
                reportId, result == ReportHandleResult.OFFLINE ? "举报已处理：内容已下架" : "举报已处理：内容未违规");
        log.info("社区举报处理: reportId={}, result={}, operator={}", reportId, result, operator);
    }

    private void offlineTarget(CommReport report, String operator) {
        try {
            if (report.getTargetType() == TargetType.POST) {
                postAppService.offline(report.getTargetId(), operator);
            } else {
                commentAppService.offline(report.getTargetId(), operator);
            }
        } catch (CommException exception) {
            log.warn("社区举报处理下架内容跳过: reportId={}, targetId={}, code={}",
                    report.getReportId(), report.getTargetId(), exception.getErrorCode().getCode());
        }
    }

    private String ownerOf(TargetType targetType, String targetId) {
        if (targetType == TargetType.POST) {
            CommPost post = postRepository.findByPostId(targetId)
                    .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                            "帖子不存在: " + targetId));
            if (!post.getStatus().visible()) {
                throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "帖子不可见: " + targetId);
            }
            return post.getUserId();
        }
        return commentAppService.requireComment(targetId).getUserId();
    }
}

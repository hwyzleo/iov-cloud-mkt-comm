package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReportCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.interaction.CommentReportTargetHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.interaction.PostReportTargetHandler;
import net.hwyz.iov.cloud.mkt.comm.service.application.interaction.ReportTargetHandlerRegistry;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommBlockRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommReportRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 举报提交与处理单元测试（US-015 / US-021）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("举报应用服务")
class CommReportAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommReportRepository reportRepository;
    @Mock
    private CommPostRepository postRepository;
    @Mock
    private CommBlockRepository blockRepository;
    @Mock
    private CommBanPolicy banPolicy;
    @Mock
    private CommNotificationDispatcher notificationDispatcher;
    @Mock
    private CommPostAppService postAppService;
    @Mock
    private CommCommentAppService commentAppService;

    private CommReportAppService appService;

    @BeforeEach
    void setUp() {
        ReportTargetHandlerRegistry handlerRegistry = new ReportTargetHandlerRegistry(
                java.util.List.of(new PostReportTargetHandler(postRepository, postAppService),
                        new CommentReportTargetHandler(commentAppService)));
        appService = new CommReportAppService(reportRepository, blockRepository, banPolicy,
                notificationDispatcher, handlerRegistry, new CommProperties(),
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(postRepository.findByPostId("cp_1")).thenReturn(Optional.of(CommPost.builder()
                .postId("cp_1").userId("u1").status(PostStatus.PUBLISHED).build()));
    }

    @Test
    @DisplayName("重复举报返回重复操作")
    void 重复举报() {
        when(reportRepository.insertIgnore(anyString(), eq("u2"), eq(TargetType.POST), eq("cp_1"),
                anyString(), eq("u2"), any())).thenReturn(false);
        CommException exception = assertThrows(CommException.class,
                () -> appService.report(CommReportCmd.builder()
                        .targetType(TargetType.POST).targetId("cp_1").reason("违规").operator("u2").build()));
        assertEquals(CommErrorCode.COMM_DUPLICATE_OPERATION.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("举报提交成功写入队列")
    void 提交举报() {
        when(reportRepository.insertIgnore(anyString(), eq("u2"), eq(TargetType.POST), eq("cp_1"),
                anyString(), eq("u2"), any())).thenReturn(true);
        appService.report(CommReportCmd.builder()
                .targetType(TargetType.POST).targetId("cp_1").reason("违规").operator("u2").build());
        verify(reportRepository).insertIgnore(anyString(), eq("u2"), eq(TargetType.POST), eq("cp_1"),
                eq("违规"), eq("u2"), any());
    }

    @Test
    @DisplayName("处理举报为下架时调用帖子下架并回执举报人")
    void 处理下架() {
        when(reportRepository.findByReportId("cr_1")).thenReturn(Optional.of(CommReport.builder()
                .reportId("cr_1").userId("u2").targetType(TargetType.POST).targetId("cp_1")
                .status(ReportStatus.PENDING).build()));
        when(reportRepository.handle(eq("cr_1"), eq(ReportHandleResult.OFFLINE), any(), eq("op"), any()))
                .thenReturn(1);
        appService.handle(CommReportCmd.builder()
                .reportId("cr_1").handleResult(ReportHandleResult.OFFLINE).operator("op").build());
        verify(postAppService).offline("cp_1", "op");
        verify(notificationDispatcher).notify(eq("u2"), eq("op"), eq(NotificationType.REPORT_RESULT),
                eq("cr_1"), anyString());
    }

    @Test
    @DisplayName("已处理举报再次处理返回重复操作")
    void 重复处理() {
        when(reportRepository.findByReportId("cr_1")).thenReturn(Optional.of(CommReport.builder()
                .reportId("cr_1").userId("u2").targetType(TargetType.POST).targetId("cp_1")
                .status(ReportStatus.HANDLED).build()));
        CommException exception = assertThrows(CommException.class,
                () -> appService.handle(CommReportCmd.builder()
                        .reportId("cr_1").handleResult(ReportHandleResult.IGNORE).operator("op").build()));
        assertEquals(CommErrorCode.COMM_DUPLICATE_OPERATION.getCode(), exception.getErrorCode().getCode());
        verify(postAppService, never()).offline(anyString(), anyString());
    }
}

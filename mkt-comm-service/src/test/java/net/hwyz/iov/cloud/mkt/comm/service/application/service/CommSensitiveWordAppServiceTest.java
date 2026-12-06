package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommSensitiveWordCmd;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommSensitiveWordRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 敏感词库管理单元测试（US-025）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("敏感词库管理")
class CommSensitiveWordAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommSensitiveWordRepository sensitiveWordRepository;
    @Mock
    private CommSensitiveWordFilter sensitiveWordFilter;

    private CommSensitiveWordAppService appService;

    @BeforeEach
    void setUp() {
        appService = new CommSensitiveWordAppService(sensitiveWordRepository, sensitiveWordFilter,
                new CommProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("重复敏感词返回冲突")
    void 重复敏感词() {
        when(sensitiveWordRepository.findByWord("广告")).thenReturn(Optional.of(CommSensitiveWord.builder()
                .word("广告").level(SensitiveLevel.MANUAL).status(EnabledStatus.ENABLED).build()));
        CommException exception = assertThrows(CommException.class,
                () -> appService.create(CommSensitiveWordCmd.builder().word("广告").operator("op").build()));
        assertEquals(CommErrorCode.COMM_SENSITIVE_WORD_CONFLICT.getCode(), exception.getErrorCode().getCode());
        verify(sensitiveWordRepository, never()).insertIgnore(any());
    }

    @Test
    @DisplayName("新增敏感词后刷新过滤器快照")
    void 新增并刷新() {
        when(sensitiveWordRepository.findByWord("广告")).thenReturn(Optional.empty());
        when(sensitiveWordRepository.insertIgnore(any())).thenReturn(true);
        var view = appService.create(CommSensitiveWordCmd.builder()
                .word("广告").level(SensitiveLevel.BLOCK).operator("op").build());
        assertEquals("BLOCK", view.getLevel());
        verify(sensitiveWordFilter).refresh();
    }

    @Test
    @DisplayName("删除不存在的敏感词返回参数错误")
    void 删除不存在() {
        when(sensitiveWordRepository.delete(anyString())).thenReturn(0);
        CommException exception = assertThrows(CommException.class,
                () -> appService.delete("不存在", "op"));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }
}

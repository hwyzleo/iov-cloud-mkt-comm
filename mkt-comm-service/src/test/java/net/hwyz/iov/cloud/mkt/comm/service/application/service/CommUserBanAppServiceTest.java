package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommBanCmd;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserBanRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
 * 用户禁言 / 封禁单元测试（US-023）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("用户处置")
class CommUserBanAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Mock
    private CommUserBanRepository userBanRepository;

    private CommUserBanAppService appService;

    @BeforeEach
    void setUp() {
        appService = new CommUserBanAppService(userBanRepository, new CommProperties(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("已有生效处置时拒绝重复处置")
    void 重复处置() {
        when(userBanRepository.findActive(anyString(), any())).thenReturn(Optional.of(CommUserBan.builder()
                .userId("u1").banType(BanType.MUTE).status(BanStatus.ACTIVE).build()));
        CommException exception = assertThrows(CommException.class,
                () -> appService.ban(CommBanCmd.builder()
                        .userId("u1").banType(BanType.BAN).operator("op").build()));
        assertEquals(CommErrorCode.COMM_DUPLICATE_OPERATION.getCode(), exception.getErrorCode().getCode());
        verify(userBanRepository, never()).insert(any());
    }

    @Test
    @DisplayName("禁言生效写入处置记录")
    void 禁言生效() {
        when(userBanRepository.findActive(anyString(), any())).thenReturn(Optional.empty());
        appService.ban(CommBanCmd.builder()
                .userId("u1").banType(BanType.MUTE).reason("刷屏")
                .endTime(NOW.plusSeconds(3600)).operator("op").build());
        ArgumentCaptor<CommUserBan> captor = ArgumentCaptor.forClass(CommUserBan.class);
        verify(userBanRepository).insert(captor.capture());
        assertEquals(BanType.MUTE, captor.getValue().getBanType());
        assertEquals(BanStatus.ACTIVE, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("失效时间早于当前时间被拒绝")
    void 失效时间非法() {
        CommException exception = assertThrows(CommException.class,
                () -> appService.ban(CommBanCmd.builder()
                        .userId("u1").banType(BanType.BAN).endTime(NOW.minusSeconds(60))
                        .operator("op").build()));
        assertEquals(CommErrorCode.COMM_INVALID_ARGUMENT.getCode(), exception.getErrorCode().getCode());
    }

    @Test
    @DisplayName("无生效处置时解除被拒绝")
    void 解除无处置() {
        when(userBanRepository.release(anyString(), anyString(), any())).thenReturn(0);
        CommException exception = assertThrows(CommException.class,
                () -> appService.unban("u1", "op"));
        assertEquals(CommErrorCode.COMM_DUPLICATE_OPERATION.getCode(), exception.getErrorCode().getCode());
    }
}

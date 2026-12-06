package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommSensitiveWordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 敏感词过滤单元测试（MKT-COMM-DSN-CR-001 §4 / US-003、US-025）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("敏感词过滤")
class CommSensitiveWordFilterTest {

    @Mock
    private CommSensitiveWordRepository sensitiveWordRepository;

    private CommSensitiveWordFilter filter;

    @BeforeEach
    void setUp() {
        filter = new CommSensitiveWordFilter(sensitiveWordRepository);
    }

    @Test
    @DisplayName("命中拦截级敏感词返回 BLOCK")
    void 命中拦截() {
        when(sensitiveWordRepository.findEnabled()).thenReturn(List.of(
                word("违禁", SensitiveLevel.BLOCK), word("广告", SensitiveLevel.MANUAL)));
        assertEquals(SensitiveLevel.BLOCK, filter.match("这里有违禁内容"));
    }

    @Test
    @DisplayName("仅命中转人工级敏感词返回 MANUAL")
    void 命中转人工() {
        when(sensitiveWordRepository.findEnabled()).thenReturn(List.of(
                word("广告", SensitiveLevel.MANUAL)));
        assertEquals(SensitiveLevel.MANUAL, filter.match("发个广告"));
    }

    @Test
    @DisplayName("未命中返回 null")
    void 未命中() {
        when(sensitiveWordRepository.findEnabled()).thenReturn(List.of(
                word("广告", SensitiveLevel.MANUAL)));
        assertNull(filter.match("正常内容"));
        assertNull(filter.match(null));
    }

    @Test
    @DisplayName("词库快照缓存，刷新后重新加载")
    void 缓存与刷新() {
        when(sensitiveWordRepository.findEnabled()).thenReturn(List.of(
                word("广告", SensitiveLevel.MANUAL)));
        filter.match("第一次");
        filter.match("第二次");
        verify(sensitiveWordRepository, times(1)).findEnabled();
        filter.refresh();
        filter.match("第三次");
        verify(sensitiveWordRepository, times(2)).findEnabled();
    }

    private CommSensitiveWord word(String value, SensitiveLevel level) {
        return CommSensitiveWord.builder()
                .word(value)
                .category("DEFAULT")
                .level(level)
                .status(EnabledStatus.ENABLED)
                .build();
    }
}

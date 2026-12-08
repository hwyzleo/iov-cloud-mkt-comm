package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommUserGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 作者展示信息解析器单元测试（MKT-COMM-DSN-CR-005 §17.2 / §17.3）。
 * <p>
 * 覆盖：空集合短路、空白过滤、去重后单次批量、降级（null/异常）返回空 Map。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("作者信息解析")
class CommAuthorResolverTest {

    @Mock
    private CommUserGateway userGateway;

    private CommAuthorResolver authorResolver;

    @BeforeEach
    void setUp() {
        authorResolver = new CommAuthorResolver(userGateway);
    }

    @Test
    @DisplayName("空集合或 null：短路，不调用网关")
    void 空集合短路() {
        assertTrue(authorResolver.resolve(null).isEmpty());
        assertTrue(authorResolver.resolve(List.of()).isEmpty());
        verify(userGateway, never()).findByUserIds(any());
    }

    @Test
    @DisplayName("全空白元素：短路，不调用网关")
    void 全空白短路() {
        assertTrue(authorResolver.resolve(Arrays.asList("", "   ", null)).isEmpty());
        verify(userGateway, never()).findByUserIds(any());
    }

    @Test
    @DisplayName("trim 与去重后仅一次批量调用")
    void 去重后一次批量() {
        when(userGateway.findByUserIds(any())).thenReturn(Map.of(
                "u1", CommUserRef.builder().userId("u1").nickname("阿耀").build()));

        Map<String, CommUserRef> authors = authorResolver.resolve(
                Arrays.asList(" u1 ", "u1", "u2", "", null));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(userGateway, times(1)).findByUserIds(captor.capture());
        assertEquals(List.of("u1", "u2"), List.copyOf(captor.getValue()));
        assertEquals("阿耀", authors.get("u1").getNickname());
    }

    @Test
    @DisplayName("网关返回 null（CIAM 降级）：返回空 Map，不抛异常")
    void 降级为空() {
        when(userGateway.findByUserIds(any())).thenReturn(null);
        assertTrue(authorResolver.resolve(List.of("u1")).isEmpty());
    }

    @Test
    @DisplayName("网关抛异常：返回空 Map，不向上抛")
    void 异常降级() {
        when(userGateway.findByUserIds(any())).thenThrow(new IllegalStateException("CIAM down"));
        assertTrue(authorResolver.resolve(List.of("u1")).isEmpty());
    }

    @Test
    @DisplayName("命中：原样返回网关结果")
    void 命中返回() {
        Map<String, CommUserRef> expected = Map.of(
                "u1", CommUserRef.builder().userId("u1").nickname("阿耀").avatarUrl("https://oss/u1.png").build());
        when(userGateway.findByUserIds(any())).thenReturn(expected);
        assertSame(expected, authorResolver.resolve(List.of("u1")));
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.sec.ciam.api.service.CiamUserService;
import net.hwyz.iov.cloud.sec.ciam.api.vo.UserBasicInfo;
import net.hwyz.iov.cloud.sec.ciam.api.vo.UserInfoBatchRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CIAM 用户信息网关单元测试（MKT-COMM-DSN-CR-004 §5 / §7）。
 * <p>
 * 覆盖：入参 trim/去重/单次批量、降级（null）、异常、部分命中、空白 userId 过滤、批量上限截断、空入参短路。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CIAM 用户信息网关")
class CiamUserGatewayImplTest {

    @Mock
    private CiamUserService ciamUserService;

    @InjectMocks
    private CiamUserGatewayImpl userGateway;

    @Test
    @DisplayName("入参 trim 去重后单次批量调用，结果按 userId 建索引")
    void 去重单次批量() {
        when(ciamUserService.getUserInfos(any())).thenReturn(List.of(
                UserBasicInfo.builder().userId("u1").nickname("阿耀").avatarUrl("https://oss/u1.png").build(),
                UserBasicInfo.builder().userId("u2").nickname("小星").build()));

        Map<String, CommUserRef> authors = userGateway.findByUserIds(
                Arrays.asList(" u1 ", "u1", null, "  ", "u2", "u1"));

        ArgumentCaptor<UserInfoBatchRequest> captor = ArgumentCaptor.forClass(UserInfoBatchRequest.class);
        verify(ciamUserService, times(1)).getUserInfos(captor.capture());
        assertEquals(List.of("u1", "u2"), captor.getValue().getUserIds(), "忽略空白、去重且保持首次出现顺序");
        assertEquals(2, authors.size());
        assertEquals("阿耀", authors.get("u1").getNickname());
        assertEquals("https://oss/u1.png", authors.get("u1").getAvatarUrl());
        assertNull(authors.get("u2").getAvatarUrl());
    }

    @Test
    @DisplayName("CIAM 降级返回 null：作者信息为空 Map，不抛异常")
    void 降级返回空() {
        when(ciamUserService.getUserInfos(any())).thenReturn(null);

        Map<String, CommUserRef> authors = userGateway.findByUserIds(List.of("u1"));

        assertNotNull(authors);
        assertTrue(authors.isEmpty(), "降级按空处理，可区分「0 条」与「不可用」由 WARN 日志承载");
    }

    @Test
    @DisplayName("Feign/运行时异常：降级为空 Map（不让 /feed 失败）")
    void 异常降级() {
        when(ciamUserService.getUserInfos(any())).thenThrow(new IllegalStateException("CIAM down"));

        assertTrue(userGateway.findByUserIds(List.of("u1")).isEmpty());
    }

    @Test
    @DisplayName("部分命中：只回填命中项，缺失用户静默缺省")
    void 部分未命中() {
        when(ciamUserService.getUserInfos(any())).thenReturn(List.of(
                UserBasicInfo.builder().userId("u1").nickname("阿耀").build()));

        Map<String, CommUserRef> authors = userGateway.findByUserIds(List.of("u1", "u2"));

        assertEquals(1, authors.size());
        assertNull(authors.get("u2"));
    }

    @Test
    @DisplayName("响应中的空白 userId 与 null 元素被过滤")
    void 过滤非法响应() {
        when(ciamUserService.getUserInfos(any())).thenReturn(Arrays.asList(
                null,
                UserBasicInfo.builder().userId(" ").nickname("脏数据").build(),
                UserBasicInfo.builder().userId("u1").nickname("阿耀").build()));

        Map<String, CommUserRef> authors = userGateway.findByUserIds(List.of("u1"));

        assertEquals(1, authors.size());
        assertEquals("阿耀", authors.get("u1").getNickname());
    }

    @Test
    @DisplayName("超过 CIAM 批量上限 100 时防御性截断")
    void 上限截断() {
        when(ciamUserService.getUserInfos(any())).thenAnswer(invocation -> {
            UserInfoBatchRequest request = invocation.getArgument(0);
            return request.getUserIds().stream()
                    .map(id -> UserBasicInfo.builder().userId(id).nickname("n-" + id).build())
                    .collect(Collectors.toList());
        });

        List<String> ids = IntStream.rangeClosed(1, 150).mapToObj(index -> "u" + index)
                .collect(Collectors.toList());
        Map<String, CommUserRef> authors = userGateway.findByUserIds(ids);

        ArgumentCaptor<UserInfoBatchRequest> captor = ArgumentCaptor.forClass(UserInfoBatchRequest.class);
        verify(ciamUserService).getUserInfos(captor.capture());
        assertEquals(100, captor.getValue().getUserIds().size(), "CIAM 去重后上限 100，超出 701001，故截断");
        assertEquals(100, authors.size());
    }

    @Test
    @DisplayName("空入参/全空白入参短路，不发起远程调用")
    void 空入参短路() {
        assertTrue(userGateway.findByUserIds(List.of()).isEmpty());
        assertTrue(userGateway.findByUserIds(null).isEmpty());
        assertTrue(userGateway.findByUserIds(Arrays.asList(null, " ")).isEmpty());
        verify(ciamUserService, never()).getUserInfos(any());
    }
}

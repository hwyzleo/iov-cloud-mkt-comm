package net.hwyz.iov.cloud.mkt.comm.api.fallback;

import net.hwyz.iov.cloud.mkt.comm.api.service.CommunitySearchService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 服务层聚合搜索降级工厂单元测试（MKT-COMM-DSN-CR-008 §20.3.4）。
 * <p>
 * 与既有 Feed/Interaction 降级（抛异常）刻意不同：本接口降级返回 {@code null}，
 * 调用方（mkt-cms）null-check 即可区分「服务不可用」与「空结果（total=0）」。
 *
 * @author hwyz_leo
 */
@DisplayName("服务层聚合搜索 - 降级")
class CommunitySearchServiceFallbackFactoryTest {

    @Test
    @DisplayName("降级返回 null（不抛异常、不伪造三域空结果）")
    void 降级返回null() {
        CommunitySearchService fallback = new CommunitySearchServiceFallbackFactory()
                .create(new IllegalStateException("mkt-comm unavailable"));

        CommunitySearchResponse response = assertDoesNotThrow(() -> fallback.search(
                "星舰", "u1", 0, 10, 0, 10, 0, 10));

        assertNull(response, "降级必须返回 null 以便调用方区分不可用与空结果");
    }

    @Test
    @DisplayName("降级：无 viewer / 全参数缺省同样返回 null")
    void 降级全参数缺省() {
        CommunitySearchService fallback = new CommunitySearchServiceFallbackFactory().create(null);
        assertNull(assertDoesNotThrow(() -> fallback.search("星舰", null, null, null, null, null,
                null, null)));
    }
}

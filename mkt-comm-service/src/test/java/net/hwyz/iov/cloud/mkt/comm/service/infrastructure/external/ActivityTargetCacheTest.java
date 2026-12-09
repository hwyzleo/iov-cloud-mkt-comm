package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 活动目标缓存单元测试（MKT-COMM-DSN-CR-007 §19.5）。
 *
 * @author hwyz_leo
 */
@DisplayName("活动目标缓存")
class ActivityTargetCacheTest {

    private CmsActivityTargetResponse response() {
        return CmsActivityTargetResponse.builder()
                .activityId("ca_1").exists(true).interactable(true)
                .commentable(true).likeable(true).build();
    }

    private CommProperties properties(int ttlSeconds) {
        CommProperties properties = new CommProperties();
        properties.getInteraction().setActivityTargetCacheTtlSeconds(ttlSeconds);
        properties.getInteraction().setActivityTargetCacheMaxSize(2);
        return properties;
    }

    @Test
    @DisplayName("正向结果窗口内命中，不做上游调用")
    void 命中缓存() {
        ActivityTargetCache cache = new ActivityTargetCache(properties(10));
        cache.put("ca_1", response());
        Optional<CmsActivityTargetResponse> cached = cache.get("ca_1");
        assertTrue(cached.isPresent());
        assertEquals("ca_1", cached.get().getActivityId());
    }

    @Test
    @DisplayName("TTL 为 0 时不缓存（等价关闭）")
    void TTL为零不缓存() {
        ActivityTargetCache cache = new ActivityTargetCache(properties(0));
        cache.put("ca_1", response());
        assertTrue(cache.get("ca_1").isEmpty());
    }

    @Test
    @DisplayName("过期后不再命中")
    void 过期不命中() throws Exception {
        ActivityTargetCache cache = new ActivityTargetCache(properties(1));
        cache.put("ca_1", response());
        Thread.sleep(1100L);
        assertTrue(cache.get("ca_1").isEmpty());
    }

    @Test
    @DisplayName("容量满时放弃缓存且不影响后续读取")
    void 容量上限() {
        ActivityTargetCache cache = new ActivityTargetCache(properties(10));
        cache.put("ca_1", response());
        cache.put("ca_2", response());
        cache.put("ca_3", response());
        assertTrue(cache.get("ca_1").isPresent());
        assertTrue(cache.get("ca_2").isPresent());
        assertTrue(cache.get("ca_3").isEmpty());
    }
}

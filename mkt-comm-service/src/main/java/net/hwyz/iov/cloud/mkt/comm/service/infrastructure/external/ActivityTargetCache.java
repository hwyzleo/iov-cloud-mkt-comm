package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 活动互动目标短期缓存（进程内，仅缓存正向结果）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5：
 * <ul>
 *   <li>窗口内同一 {@code activityId} 对 mkt-cms 的调用次数 ≤1；</li>
 *   <li><b>仅缓存正向结果</b>：新发布/刚开启开关的活动立即生效，刚下线的活动最多 TTL 后被拒；</li>
 *   <li>不引入新中间件（Redis 等），多实例各自缓存不影响正确性（fail-closed 优先）。</li>
 * </ul>
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class ActivityTargetCache {

    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    private final long ttlMillis;

    private final int maxSize;

    public ActivityTargetCache(CommProperties properties) {
        CommProperties.Interaction interaction = properties.getInteraction();
        this.ttlMillis = Math.max(0, interaction.getActivityTargetCacheTtlSeconds()) * 1000L;
        this.maxSize = Math.max(1, interaction.getActivityTargetCacheMaxSize());
    }

    /**
     * 读取未过期的正向快照
     *
     * @param activityId 活动标识
     * @return 快照（未命中/已过期为空）
     */
    public Optional<CmsActivityTargetResponse> get(String activityId) {
        if (ttlMillis <= 0 || activityId == null) {
            return Optional.empty();
        }
        Entry entry = cache.get(activityId);
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.expireAt <= System.currentTimeMillis()) {
            cache.remove(activityId, entry);
            return Optional.empty();
        }
        return Optional.of(entry.response);
    }

    /**
     * 缓存正向结果（容量满时先清理过期项，仍满则放弃缓存，不影响主流程）
     *
     * @param activityId 活动标识
     * @param response   正向响应
     */
    public void put(String activityId, CmsActivityTargetResponse response) {
        if (ttlMillis <= 0 || activityId == null || response == null) {
            return;
        }
        if (cache.size() >= maxSize) {
            purgeExpired();
            if (cache.size() >= maxSize) {
                log.warn("活动目标缓存已满，跳过本次缓存: size={}", cache.size());
                return;
            }
        }
        cache.put(activityId, new Entry(response, System.currentTimeMillis() + ttlMillis));
    }

    /**
     * 清空缓存（供运维/测试使用）
     */
    public void clear() {
        cache.clear();
    }

    private void purgeExpired() {
        long now = System.currentTimeMillis();
        cache.entrySet().removeIf(entry -> entry.getValue().expireAt <= now);
    }

    private static final class Entry {

        private final CmsActivityTargetResponse response;

        private final long expireAt;

        private Entry(CmsActivityTargetResponse response, long expireAt) {
            this.response = response;
            this.expireAt = expireAt;
        }
    }
}

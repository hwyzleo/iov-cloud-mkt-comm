package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommUserGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 作者展示信息解析器（应用层，MKT-COMM-DSN-CR-005 §17.2 / §17.3）。
 * <p>
 * 统一「过滤空白 → trim → 去重 → 空集合短路 → <b>一次</b>批量调用」口径，供帖子列表/详情/评论
 * 装配共用，禁止 N+1；解析结果以 {@code Map} 返回并由调用方在<b>本次请求内</b>复用
 * （详情请求由调用方先合并「帖子作者 ∪ 评论作者」，因此单次请求只调用一次）。
 * <p>
 * 降级语义：网关契约保证不抛异常、不返回 {@code null}，此处仍做双保险 —— 任何失败统一
 * 返回空 {@code Map} 并打 WARN（仅记脱敏类别：批次大小），由装配方将作者字段置 {@code null}。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CommAuthorResolver {

    private final CommUserGateway userGateway;

    /**
     * 批量解析作者展示信息
     *
     * @param userIds 待解析用户标识集合（可空、可含空白与重复）
     * @return {@code userId → 展示信息}；无有效入参、无命中或不可用时为空 {@code Map}（不为 {@code null}）
     */
    public Map<String, CommUserRef> resolve(Collection<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        List<String> batch = userIds.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .toList();
        if (batch.isEmpty()) {
            return Map.of();
        }
        try {
            Map<String, CommUserRef> authors = userGateway.findByUserIds(batch);
            if (authors == null || authors.isEmpty()) {
                log.warn("作者信息批量查询无命中，作者字段置空: batchSize={}", batch.size());
                return Map.of();
            }
            return authors;
        } catch (RuntimeException exception) {
            // 作者信息是展示增强，任何失败都不得中断浏览
            log.warn("作者信息批量查询失败，作者字段置空: batchSize={}, cause={}",
                    batch.size(), exception.getMessage());
            return Map.of();
        }
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommUserGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.sec.ciam.api.service.CiamUserService;
import net.hwyz.iov.cloud.sec.ciam.api.vo.UserBasicInfo;
import net.hwyz.iov.cloud.sec.ciam.api.vo.UserInfoBatchRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户展示信息网关实现（SEC-CIAM Feign 只读）。
 * <p>
 * MKT-COMM-DSN-CR-004 §2 / §5：
 * <ul>
 *   <li>入参 trim、去重、忽略空白元素后<b>一次</b>批量调用 {@code POST /api/service/user/v1/user/infos}；</li>
 *   <li>CIAM 降级返回 {@code null}（不可用）与 Feign/其它运行时异常，统一降级为空 {@code Map} 并打 WARN，
 *       调用方据此将作者字段置 {@code null}，{@code /feed} 仍正常返回；</li>
 *   <li>不存在的 {@code userId} 静默缺省（不返回占位对象），本条由 CIAM 侧保证；</li>
 *   <li>批量上限 100（CIAM 约定），当前 {@code /feed} 上限 50 已在调用侧收敛，此处仅做防御性截断。</li>
 * </ul>
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CiamUserGatewayImpl implements CommUserGateway {

    /**
     * CIAM 批量接口去重后入参上限（SEC-CIAM-DSN-CR-011 §16.2，超出返回 701001）
     */
    private static final int BATCH_LIMIT = 100;

    private final CiamUserService ciamUserService;

    @Override
    public Map<String, CommUserRef> findByUserIds(Collection<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        List<String> batch = userIds.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .limit(BATCH_LIMIT)
                .toList();
        if (batch.isEmpty()) {
            return Map.of();
        }
        try {
            List<UserBasicInfo> infos = ciamUserService.getUserInfos(
                    UserInfoBatchRequest.builder().userIds(batch).build());
            if (infos == null) {
                // CIAM 降级语义：null 表示服务不可用，与「查到 0 条」区分
                log.warn("CIAM 用户信息批量查询降级，作者信息置空: batchSize={}", batch.size());
                return Map.of();
            }
            Map<String, CommUserRef> authors = new HashMap<>(Math.max(4, infos.size()));
            for (UserBasicInfo info : infos) {
                if (info == null || !StringUtils.hasText(info.getUserId())) {
                    continue;
                }
                authors.putIfAbsent(info.getUserId(), CommUserRef.builder()
                        .userId(info.getUserId())
                        .nickname(info.getNickname())
                        .avatarUrl(info.getAvatarUrl())
                        .build());
            }
            if (authors.size() < batch.size()) {
                log.warn("CIAM 用户信息批量查询部分未命中: batchSize={}, hit={}", batch.size(), authors.size());
            }
            return authors;
        } catch (RuntimeException exception) {
            // 双保险：即使框架 fallback 未生效（Feign 直抛），/feed 也不得失败
            log.warn("CIAM 用户信息批量查询失败，作者信息置空: batchSize={}, cause={}",
                    batch.size(), exception.getMessage());
            return Map.of();
        }
    }
}

package net.hwyz.iov.cloud.mkt.comm.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunitySearchService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 社区服务层聚合搜索降级处理。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3.4：与既有 Feed/Interaction 降级（抛异常）刻意不同，本接口降级返回 {@code null}：
 * 调用方（mkt-cms）null-check 即可区分「服务不可用」与「空结果（total=0、items=[]）」，
 * 无需 try/catch；不返回伪装成「三域皆空」的伪空对象。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class CommunitySearchServiceFallbackFactory implements FallbackFactory<CommunitySearchService> {

    @Override
    public CommunitySearchService create(Throwable throwable) {
        return (keyword, viewer, postPage, postSize, topicPage, topicSize, groupPage, groupSize) -> {
            // 关键词属用户输入，日志不回显原文
            log.error("服务层聚合搜索降级: hasViewer={}, cause={}", viewer != null,
                    throwable == null ? null : throwable.getMessage());
            return null;
        };
    }
}

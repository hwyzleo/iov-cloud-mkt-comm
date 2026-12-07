package net.hwyz.iov.cloud.mkt.comm.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunityFeedService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedCursorResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 社区探索页只读服务降级处理。
 * <p>
 * 降级不返回伪装成「无内容」的空列表：调用方必须能够区分「社区确实为空」与「服务不可用」，
 * 因此这里抛异常交由调用方按自身策略处理（MKT-COMM-DSN-CR-002 §13.3）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class CommunityFeedServiceFallbackFactory implements FallbackFactory<CommunityFeedService> {

    @Override
    public CommunityFeedService create(Throwable throwable) {
        return new CommunityFeedService() {

            @Override
            public CommunityFeedCursorResponse listFeed(String type, String cursor, Integer limit) {
                log.error("读取社区信息流失败: type={}, hasCursor={}, limit={}, cause={}",
                        type, cursor != null, limit, throwable.getMessage());
                throw new IllegalStateException("读取社区信息流失败，mkt-comm 未返回可用数据", throwable);
            }

            @Override
            public CommunityGroupPageResponse listGroups(String type, Integer page, Integer size) {
                log.error("读取社区群组失败: type={}, page={}, size={}, cause={}",
                        type, page, size, throwable.getMessage());
                throw new IllegalStateException("读取社区群组失败，mkt-comm 未返回可用数据", throwable);
            }
        };
    }
}

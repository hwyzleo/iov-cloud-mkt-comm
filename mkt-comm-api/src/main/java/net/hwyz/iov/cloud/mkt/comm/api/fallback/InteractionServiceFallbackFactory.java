package net.hwyz.iov.cloud.mkt.comm.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.api.service.InteractionService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.InteractionCountResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 通用互动计数只读服务降级处理。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5.1：降级不返回伪装成「无互动」的 0，
 * 调用方（mkt-cms）必须能够区分「确实无互动」与「服务不可用」，由调用方按自身策略决定是否阻断页面。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class InteractionServiceFallbackFactory implements FallbackFactory<InteractionService> {

    @Override
    public InteractionService create(Throwable throwable) {
        return new InteractionService() {

            @Override
            public List<InteractionCountResponse> counts(String bizType, List<String> bizIds) {
                log.error("读取社区互动计数失败: bizType={}, batchSize={}, cause={}",
                        bizType, bizIds == null ? 0 : bizIds.size(), throwable.getMessage());
                throw new IllegalStateException("读取社区互动计数失败，mkt-comm 未返回可用数据", throwable);
            }
        };
    }
}

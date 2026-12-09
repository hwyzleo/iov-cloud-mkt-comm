package net.hwyz.iov.cloud.mkt.comm.api.service;

import net.hwyz.iov.cloud.mkt.comm.api.vo.response.InteractionCountResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 社区通用互动子域只读服务接口（供 mkt-cms 读取活动互动计数）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5.1：路径前缀固定 {@code /api/service/comm/v1}；只读、无副作用；
 * 入参 {@code bizType + bizIds}（批量），空集合短路返回空列表，缺失目标的计数按 0 返回；
 * 降级不返回伪装成 0 的伪数据（见 {@code InteractionServiceFallbackFactory}）。
 * <p>
 * 说明：活动目标的「是否存在/是否可互动」真相源在 mkt-cms，故本接口<b>不</b>暴露目标校验能力，
 * 以避免形成 {@code mkt-cms → mkt-comm → mkt-cms} 的绕回依赖；comm 自身的写前校验走内部领域端口。
 *
 * @author hwyz_leo
 */
@FeignClient(name = "mkt-comm", contextId = "interactionService",
        path = "/api/service/comm/v1")
public interface InteractionService {

    /**
     * 批量读取互动计数
     *
     * @param bizType 互动目标类型：POST / ACTIVITY
     * @param bizIds  目标业务标识集合（去重保序，空集合返回空列表）
     * @return 每个目标的点赞数与可见评论数
     */
    @GetMapping("/interaction/counts")
    List<InteractionCountResponse> counts(@RequestParam("bizType") String bizType,
                                          @RequestParam("bizIds") List<String> bizIds);
}

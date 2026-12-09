package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.api.service.InteractionService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.InteractionCountResponse;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommServiceAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommInteractionStatAppService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 社区通用互动只读服务接口实现（供 mkt-cms 读取活动互动计数）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5.1：路径前缀固定 {@code /api/service/comm/v1}；只读无副作用；
 * 空集合短路返回空列表，缺失目标计数为 0，不返回伪装数据。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/service/comm/v1")
public class ServiceInteractionController implements InteractionService {

    private final CommInteractionStatAppService interactionStatAppService;

    @Override
    public List<InteractionCountResponse> counts(String bizType, List<String> bizIds) {
        return CommServiceAssembler.toInteractionCounts(
                interactionStatAppService.counts(bizType, bizIds));
    }
}

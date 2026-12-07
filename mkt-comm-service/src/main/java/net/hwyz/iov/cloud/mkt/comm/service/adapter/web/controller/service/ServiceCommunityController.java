package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunityFeedService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommServiceAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommDiscoverAppService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区探索页只读服务接口实现（供 mkt-cms 探索页编排调用）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.3：路径前缀固定 {@code /api/service/comm/v1}；
 * 只返回公开可见内容（已发布帖子、正常且非私密群组），只读无副作用。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/service/comm/v1")
public class ServiceCommunityController implements CommunityFeedService {

    private final CommDiscoverAppService discoverAppService;

    @Override
    public CommunityFeedPageResponse listFeed(String type, Integer page, Integer size) {
        return CommServiceAssembler.toFeedPage(discoverAppService.feed(type, page, size));
    }

    @Override
    public CommunityGroupPageResponse listGroups(String type, Integer page, Integer size) {
        return CommServiceAssembler.toGroupPage(discoverAppService.groups(type, page, size));
    }
}

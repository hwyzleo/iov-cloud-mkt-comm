package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.controller.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.api.service.CommunitySearchService;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchResponse;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler.CommServiceAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommSearchAppService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社区服务层聚合搜索接口实现（供 mkt-cms 探索页聚合搜索编排调用）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3：路径前缀固定 {@code /api/service/comm/v1}；
 * 一次返回帖子/话题/群组三域、分域独立分页；只读无副作用；
 * 服务间接口不使用 {@code ApiResponse} 信封（与既有 Feed/Interaction 服务接口一致）。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/service/comm/v1")
public class ServiceSearchController implements CommunitySearchService {

    private final CommSearchAppService searchAppService;

    @Override
    public CommunitySearchResponse search(String keyword, String viewer,
                                          Integer postPage, Integer postSize,
                                          Integer topicPage, Integer topicSize,
                                          Integer groupPage, Integer groupSize) {
        return CommServiceAssembler.toSearchResult(searchAppService.search(viewer, keyword,
                postPage, postSize, topicPage, topicSize, groupPage, groupSize));
    }
}

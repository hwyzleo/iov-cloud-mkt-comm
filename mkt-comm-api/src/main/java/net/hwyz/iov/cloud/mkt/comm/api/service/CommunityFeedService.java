package net.hwyz.iov.cloud.mkt.comm.api.service;

import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 社区探索页只读服务接口（供 mkt-cms 探索页编排调用）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.3：路径前缀固定 {@code /api/service/comm/v1}，
 * 只提供公开可见内容（已发布帖子、正常且非私密群组），物理分页下沉数据库；
 * mkt-cms 侧组件类型/跳转目标扩展属 mkt-cms 的 CR，不在本服务范围。
 *
 * @author hwyz_leo
 */
@FeignClient(name = "mkt-comm", path = "/api/service/comm/v1")
public interface CommunityFeedService {

    /**
     * 社区信息流（只读，仅已发布内容）
     *
     * @param type 排序类型：latest 最新（缺省）/ hot 热门
     * @param page 页码（从 0 开始）
     * @param size 页大小
     * @return 信息流分页
     */
    @GetMapping("/feed")
    CommunityFeedPageResponse listFeed(@RequestParam(value = "type", required = false) String type,
                                       @RequestParam(value = "page", required = false) Integer page,
                                       @RequestParam(value = "size", required = false) Integer size);

    /**
     * 社区群组（只读，仅正常状态且非私密群组）
     *
     * @param type 群组类型：CAR_FRIEND / INTEREST（缺省全部）
     * @param page 页码（从 0 开始）
     * @param size 页大小
     * @return 群组分页
     */
    @GetMapping("/group")
    CommunityGroupPageResponse listGroups(@RequestParam(value = "type", required = false) String type,
                                          @RequestParam(value = "page", required = false) Integer page,
                                          @RequestParam(value = "size", required = false) Integer size);
}

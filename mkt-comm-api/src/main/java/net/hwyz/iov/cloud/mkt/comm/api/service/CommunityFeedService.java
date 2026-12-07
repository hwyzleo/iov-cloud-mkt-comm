package net.hwyz.iov.cloud.mkt.comm.api.service;

import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedCursorResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 社区探索页只读服务接口（供 mkt-cms 探索页编排调用）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.3：路径前缀固定 {@code /api/service/comm/v1}，
 * 只提供公开可见内容（已发布帖子、正常且非私密群组）；
 * mkt-cms 侧组件类型/跳转目标扩展属 mkt-cms 的 CR，不在本服务范围。
 * <p>
 * MKT-COMM-DSN-CR-003：{@code /feed} 改为 keyset 游标分页（实时流 offset 会重复/跳条），
 * {@code /group} 维持 offset 分页（群组新增频率低、量级小、排序稳定，offset 无漂移风险，
 * 且 mkt-cms 侧无需为该组件引入游标状态）。
 *
 * @author hwyz_leo
 */
@FeignClient(name = "mkt-comm", path = "/api/service/comm/v1")
public interface CommunityFeedService {

    /**
     * 社区信息流（只读，仅已发布内容，keyset 游标分页）
     * <p>
     * 排序键：latest 为 {@code (create_time, id)} 倒序，翻页不重复、不跳条；
     * hot 为 {@code (热度分, create_time, id)} 倒序，热度分按浏览+点赞+评论实时计算，
     * 两次翻页间热度变化会导致轻微漂移（MKT-COMM-DSN-CR-003 §2 方案 B，榜单快照留待后续 CR）。
     *
     * @param type   排序类型：latest 最新（缺省）/ hot 热门
     * @param cursor 续翻游标（首页为空；不透明字符串，非法/被篡改返回参数错误）
     * @param limit  每批条数（缺省 10，上限 50）
     * @return 信息流游标分页（items + nextCursor + hasMore）
     */
    @GetMapping("/feed")
    CommunityFeedCursorResponse listFeed(@RequestParam(value = "type", required = false) String type,
                                         @RequestParam(value = "cursor", required = false) String cursor,
                                         @RequestParam(value = "limit", required = false) Integer limit);

    /**
     * 社区群组（只读，仅正常状态且非私密群组，offset 分页）
     * <p>
     * 与 {@code /feed} 的分页模型差异见类注释（MKT-COMM-DSN-CR-003 §4.2）。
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

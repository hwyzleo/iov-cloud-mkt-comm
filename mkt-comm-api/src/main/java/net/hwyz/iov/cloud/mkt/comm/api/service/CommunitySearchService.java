package net.hwyz.iov.cloud.mkt.comm.api.service;

import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 社区服务层聚合搜索只读服务接口（供 mkt-cms 探索页聚合搜索编排调用）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3：路径前缀固定 {@code /api/service/comm/v1}，
 * 单接口一次返回「帖子 / 话题 / 群组」三域，各域<b>独立</b> offset 分页；
 * 只读无副作用，不返回当前用户个性化状态（点赞/收藏/关注）：
 * <ul>
 *     <li>帖子域：仅已发布（PUBLISHED），{@code viewer} 非空时排除双向拉黑内容；</li>
 *     <li>话题域：仅正常状态（NORMAL），按 {@code post_count} 倒序；</li>
 *     <li>群组域：仅正常状态（NORMAL）且非私密，按创建时间倒序。</li>
 * </ul>
 * 降级语义与既有 {@link CommunityFeedService}/{@link InteractionService}（抛异常）刻意不同：
 * 见 {@code CommunitySearchServiceFallbackFactory}，返回 {@code null} 表示「服务不可用」，
 * 调用方 null-check 即可与「空结果（total=0）」区分，无需 try/catch。
 *
 * @author hwyz_leo
 */
@FeignClient(name = "mkt-comm", contextId = "communitySearchService",
        path = "/api/service/comm/v1")
public interface CommunitySearchService {

    /**
     * 聚合搜索（帖子 + 话题 + 群组，各域独立分页）
     *
     * @param keyword   关键词（必填；trim 后长度 2~64，否则参数错误）
     * @param viewer    查看者 userId（可选；登录态时由 CMS 透传，仅用于帖子域双向拉黑排除，不参与个性化）
     * @param postPage  帖子域页码（从 0 开始，缺省 0）
     * @param postSize  帖子域页大小（缺省 10，上限 50）
     * @param topicPage 话题域页码（从 0 开始，缺省 0）
     * @param topicSize 话题域页大小（缺省 10，上限 50）
     * @param groupPage 群组域页码（从 0 开始，缺省 0）
     * @param groupSize 群组域页大小（缺省 10，上限 50）
     * @return 三域聚合搜索结果（正常路径恒非空）；服务不可用降级时为 {@code null}
     */
    @GetMapping("/search")
    CommunitySearchResponse search(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "viewer", required = false) String viewer,
            @RequestParam(value = "postPage", required = false) Integer postPage,
            @RequestParam(value = "postSize", required = false) Integer postSize,
            @RequestParam(value = "topicPage", required = false) Integer topicPage,
            @RequestParam(value = "topicSize", required = false) Integer topicSize,
            @RequestParam(value = "groupPage", required = false) Integer groupPage,
            @RequestParam(value = "groupSize", required = false) Integer groupSize);
}

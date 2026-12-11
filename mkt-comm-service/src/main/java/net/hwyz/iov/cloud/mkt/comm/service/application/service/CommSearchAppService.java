package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchResultView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 服务层聚合搜索应用服务（MKT-COMM-DSN-CR-008）。
 * <p>
 * 供 mkt-cms 探索页「聚合搜索」编排调用：一次关键词查询返回帖子/话题/群组三域，各域<b>独立</b> offset 分页。
 * 只读无副作用；复用既有仓储查询（帖子 content LIKE、话题 name LIKE、群组 name/简介 LIKE），
 * 不新增专用 SQL、不新增索引、不跨服务读放大。
 * <ul>
 *     <li>帖子域：{@code status=PUBLISHED} + keyword + 双向拉黑排除（viewer 非空时），排序 {@code create_time DESC, id DESC}；</li>
 *     <li>话题域：{@code status=NORMAL} + keyword + {@code orderByPostCount}（{@code post_count DESC, id DESC}）；</li>
 *     <li>群组域：{@code status=NORMAL} + 非私密 + keyword，复用 {@link CommGroupAppService#list} 既有装配（含车系展示名）。</li>
 * </ul>
 * 帖子作者昵称/头像复用 {@link CommPostAppService#toViews} 唯一漏斗（单请求 CIAM 批量 1 次）；
 * 契约不暴露个性化字段，故 {@code toViews} 以 {@code null} viewer 调用，避免多余的点赞/收藏/关注查询。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommSearchAppService {

    private final CommPostRepository postRepository;
    private final CommTopicRepository topicRepository;
    private final CommGroupAppService groupAppService;
    private final CommPostAppService postAppService;
    private final CommBlockedUserResolver blockedUserResolver;
    private final CommProperties properties;

    /**
     * 聚合搜索（帖子 + 话题 + 群组，各域独立物理分页）
     *
     * @param viewer    查看者 userId（可空；仅用于帖子域双向拉黑排除，不参与个性化）
     * @param keyword   关键词（trim 后 2~64）
     * @param postPage  帖子域页码（从 0 开始）
     * @param postSize  帖子域页大小（缺省 10，上限 50）
     * @param topicPage 话题域页码（从 0 开始）
     * @param topicSize 话题域页大小（缺省 10，上限 50）
     * @param groupPage 群组域页码（从 0 开始）
     * @param groupSize 群组域页大小（缺省 10，上限 50）
     * @return 三域聚合搜索结果视图（三域恒非空）
     */
    public CommSearchResultView search(String viewer, String keyword,
                                       Integer postPage, Integer postSize,
                                       Integer topicPage, Integer topicSize,
                                       Integer groupPage, Integer groupSize) {
        String keywordValue = CommGuard.requireSearchKeyword(keyword,
                properties.getSearch().getKeywordMinLength());
        // 关键词已校验，三域仅做分页归一化（各自独立，避免一域翻页影响其它域）
        int[] postPaging = paging(postPage, postSize);
        int[] topicPaging = paging(topicPage, topicSize);
        int[] groupPaging = paging(groupPage, groupSize);

        return CommSearchResultView.builder()
                .posts(searchPosts(viewer, keywordValue, postPaging))
                .topics(searchTopics(keywordValue, topicPaging))
                .groups(searchGroups(keywordValue, groupPaging))
                .build();
    }

    private CommPageView<CommPostView> searchPosts(String viewer, String keyword, int[] paging) {
        List<String> excludeUserIds = blockedUserResolver.excludedUserIds(viewer);
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .keyword(keyword)
                .excludeUserIds(excludeUserIds)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.<CommPostView, CommPostView>of(
                postAppService.toViews(result.getItems(), null, properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    private CommPageView<CommTopicView> searchTopics(String keyword, int[] paging) {
        CommPage<CommTopic> result = topicRepository.search(CommTopicQuery.builder()
                .status(TopicStatus.NORMAL)
                .keyword(keyword)
                .orderByPostCount(true)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toTopicView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 群组域：复用 {@link CommGroupAppService#list}（正常状态 + 非私密 + 名称/简介关键词，创建时间倒序），
     * 以复用既有装配（车系展示名 EDD-MDM 只读、缺失置 null）；CMS 编排不涉及群组成员关系，故 viewer 传 {@code null}。
     */
    private CommPageView<CommGroupView> searchGroups(String keyword, int[] paging) {
        return groupAppService.list(null, null, keyword, paging[0], paging[1]);
    }

    private int[] paging(Integer page, Integer size) {
        return CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
    }
}

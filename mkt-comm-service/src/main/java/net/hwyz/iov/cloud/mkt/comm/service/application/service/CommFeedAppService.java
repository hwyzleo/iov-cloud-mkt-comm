package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FeedType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommFollowRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社区信息流 / 话题 / 搜索应用服务（US-010 / US-013 / US-014）。
 * <p>
 * 关注流用 SQL 子查询表达「作者 ∈ 关注集合」；拉黑关系在 SQL 层排除；
 * 搜索走数据库分页（平台未接入 Elasticsearch，初版等价语义，ES 升级见 CR 记录）。
 * MKT-COMM-DSN-CR-008 §20.5：双向拉黑口径下沉到 {@link CommBlockedUserResolver}，
 * 与服务层聚合搜索共用，C 端语义不变。
 * MKT-COMM-DSN-CR-009：搜索用户域补齐昵称头像（CIAM 单请求一次批量）与关注状态；与帖子域
 * 各自一次批量、不跨域合并。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommFeedAppService {

    private final CommPostRepository postRepository;
    private final CommTopicRepository topicRepository;
    private final CommBlockedUserResolver blockedUserResolver;
    private final CommPostAppService postAppService;
    private final CommAuthorResolver authorResolver;
    private final CommFollowRepository followRepository;
    private final CommProperties properties;

    /**
     * 信息流（US-013：物理分页 + 拉黑排除）
     *
     * @param viewer 当前用户（可空：最新/推荐流未登录可浏览）
     * @param type   信息流类型
     * @param page   页码
     * @param size   页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> feed(String viewer, String type, Integer page, Integer size) {
        FeedType feedType = CommGuard.parseEnum(type, FeedType.class, FeedType.LATEST, "type");
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        String followerId = null;
        if (feedType == FeedType.FOLLOWING) {
            followerId = CommGuard.requireUserId(viewer);
        }
        CommPostQuery query = CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .followerId(followerId)
                .excludeUserIds(blockedUsers(viewer))
                .page(paging[0])
                .size(paging[1])
                .build();
        CommPage<CommPost> result = postRepository.search(query);
        return CommPageView.of(postAppService.toViews(result.getItems(), viewer,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 话题列表（US-010：置顶优先）
     *
     * @param page 页码
     * @param size 页大小
     * @return 话题分页
     */
    public CommPageView<CommTopicView> topics(Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommTopic> result = topicRepository.search(CommTopicQuery.builder()
                .status(TopicStatus.NORMAL)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toTopicView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 话题帖子列表（US-010：物理分页，封禁话题存量可查看）
     *
     * @param viewer  当前用户（可空）
     * @param topicId 话题标识
     * @param page    页码
     * @param size    页大小
     * @return 帖子分页
     */
    public CommPageView<CommPostView> topicPosts(String viewer, String topicId, Integer page, Integer size) {
        String topicIdValue = CommGuard.requireText(topicId, "话题标识", 64);
        topicRepository.findByTopicId(topicIdValue)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_TOPIC_NOT_FOUND,
                        "话题不存在: " + topicIdValue));
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> result = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .topicId(topicIdValue)
                .excludeUserIds(blockedUsers(viewer))
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(postAppService.toViews(result.getItems(), viewer,
                        properties.getFeedImageLimit()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 搜索帖子与用户（US-014：仅已发布内容；物理分页）
     *
     * @param viewer  当前用户（可空）
     * @param keyword 关键词
     * @param page    页码
     * @param size    页大小
     * @return 搜索结果
     */
    public CommSearchView search(String viewer, String keyword, Integer page, Integer size) {
        String keywordValue = CommGuard.requireText(keyword, "关键词", 64);
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommPost> posts = postRepository.search(CommPostQuery.builder()
                .status(PostStatus.PUBLISHED)
                .keyword(keywordValue)
                .excludeUserIds(blockedUsers(viewer))
                .page(paging[0])
                .size(paging[1])
                .build());
        CommPage<String> users = postRepository.searchUserIds(keywordValue, paging[0], paging[1]);
        return CommSearchView.builder()
                .posts(CommPageView.of(postAppService.toViews(posts.getItems(), viewer,
                                properties.getFeedImageLimit()),
                        posts.getTotal(), posts.getPage(), posts.getSize(), view -> view))
                .users(toUserRefPage(viewer, users))
                .build();
    }

    /**
     * 搜索用户域装配（MKT-COMM-DSN-CR-009）：昵称/头像一次批量解析；查看者已登录时关注状态一次批量判定。
     *
     * @param viewer 当前用户（可空）
     * @param users  用户标识分页
     * @return 用户引用视图分页
     */
    private CommPageView<CommUserRefView> toUserRefPage(String viewer, CommPage<String> users) {
        List<String> userIds = users.getItems();
        Map<String, CommUserRef> authors = authorResolver.resolve(userIds);
        Set<String> followedUserIds = StringUtils.hasText(viewer) && !userIds.isEmpty()
                ? followRepository.findFollowedUserIds(viewer, userIds) : Set.of();
        return CommPageView.of(userIds.stream()
                        .map(userId -> CommViewAssembler.toUserRefView(userId,
                                authors.get(userId), followedUserIds.contains(userId)))
                        .collect(Collectors.toList()),
                users.getTotal(), users.getPage(), users.getSize(), view -> view);
    }

    private List<String> blockedUsers(String viewer) {
        return blockedUserResolver.excludedUserIds(viewer);
    }
}

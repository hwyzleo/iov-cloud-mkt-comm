package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler;

import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedCursorResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityFeedItemResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupItemResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityGroupPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityPostSearchPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchPostItemResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunitySearchTopicItemResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.CommunityTopicSearchPageResponse;
import net.hwyz.iov.cloud.mkt.comm.api.vo.response.InteractionCountResponse;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCursorView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDiscoverFeedItemView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommInteractionCountView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSearchResultView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommStatView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 探索页只读服务出参装配（应用视图 → mkt-comm-api 契约 DTO）。
 *
 * @author hwyz_leo
 */
public final class CommServiceAssembler {

    private CommServiceAssembler() {
    }

    /**
     * 信息流游标分页出参（MKT-COMM-DSN-CR-003 §4.1 / MKT-COMM-DSN-CR-004 §4.1）
     *
     * @param page 应用游标视图
     * @return API 游标分页出参
     */
    public static CommunityFeedCursorResponse toFeedCursor(CommCursorView<CommDiscoverFeedItemView> page) {
        List<CommunityFeedItemResponse> items = page.getItems() == null ? List.of()
                : page.getItems().stream().map(CommServiceAssembler::toFeedItem).collect(Collectors.toList());
        return CommunityFeedCursorResponse.builder()
                .items(items)
                .nextCursor(page.getNextCursor())
                .hasMore(page.isHasMore())
                .build();
    }

    /**
     * 聚合搜索出参（MKT-COMM-DSN-CR-008 §20.3.2）：三域恒非空，items 恒为空列表
     *
     * @param result 应用搜索结果视图
     * @return API 聚合搜索出参
     */
    public static CommunitySearchResponse toSearchResult(CommSearchResultView result) {
        return CommunitySearchResponse.builder()
                .posts(toSearchPostPage(result.getPosts()))
                .topics(toSearchTopicPage(result.getTopics()))
                .groups(toGroupPage(result.getGroups()))
                .build();
    }

    /**
     * 群组分页出参
     *
     * @param page 应用分页视图
     * @return API 分页出参
     */
    public static CommunityGroupPageResponse toGroupPage(CommPageView<CommGroupView> page) {
        List<CommunityGroupItemResponse> items = page.getItems() == null ? List.of()
                : page.getItems().stream().map(CommServiceAssembler::toGroupItem).collect(Collectors.toList());
        return CommunityGroupPageResponse.builder()
                .total(page.getTotal())
                .page(page.getPage())
                .size(page.getSize())
                .items(items)
                .build();
    }

    /**
     * 互动计数批量出参（MKT-COMM-DSN-CR-007 §19.5.1）
     *
     * @param counts 应用计数视图
     * @return API 计数出参
     */
    public static List<InteractionCountResponse> toInteractionCounts(List<CommInteractionCountView> counts) {
        if (counts == null || counts.isEmpty()) {
            return List.of();
        }
        return counts.stream()
                .map(view -> InteractionCountResponse.builder()
                        .bizId(view.getBizId())
                        .likeCount(view.getLikeCount())
                        .commentCount(view.getCommentCount())
                        .build())
                .collect(Collectors.toList());
    }

    private static CommunityFeedItemResponse toFeedItem(CommDiscoverFeedItemView item) {
        CommPostView view = item.getPost();
        CommStatView stat = view.getStat();
        return CommunityFeedItemResponse.builder()
                .postId(view.getPostId())
                .userId(view.getUserId())
                .authorName(item.getAuthorName())
                .authorAvatarUrl(item.getAuthorAvatarUrl())
                .content(view.getContent())
                .images(view.getImages() == null ? List.of() : view.getImages())
                .topics(view.getTopics() == null ? List.of() : view.getTopics())
                .groupId(view.getGroupId() == null ? "" : view.getGroupId())
                .viewCount(stat == null ? 0L : stat.getViewCount())
                .likeCount(stat == null ? 0L : stat.getLikeCount())
                .commentCount(stat == null ? 0L : stat.getCommentCount())
                .createdAt(view.getCreatedAt())
                .build();
    }

    private static CommunityPostSearchPageResponse toSearchPostPage(CommPageView<CommPostView> page) {
        if (page == null) {
            return CommunityPostSearchPageResponse.empty(0, 0);
        }
        List<CommunitySearchPostItemResponse> items = page.getItems() == null ? List.of()
                : page.getItems().stream().map(CommServiceAssembler::toSearchPostItem)
                .collect(Collectors.toList());
        return CommunityPostSearchPageResponse.builder()
                .total(page.getTotal())
                .page(page.getPage())
                .size(page.getSize())
                .items(items)
                .build();
    }

    private static CommunityTopicSearchPageResponse toSearchTopicPage(CommPageView<CommTopicView> page) {
        if (page == null) {
            return CommunityTopicSearchPageResponse.empty(0, 0);
        }
        List<CommunitySearchTopicItemResponse> items = page.getItems() == null ? List.of()
                : page.getItems().stream()
                .map(view -> CommunitySearchTopicItemResponse.builder()
                        .topicId(view.getTopicId())
                        .name(view.getName())
                        .postCount(view.getPostCount())
                        .build())
                .collect(Collectors.toList());
        return CommunityTopicSearchPageResponse.builder()
                .total(page.getTotal())
                .page(page.getPage())
                .size(page.getSize())
                .items(items)
                .build();
    }

    /**
     * 聚合搜索帖子条目：与信息流条目同一字段口径，但不含个性化状态（MKT-COMM-DSN-CR-008 §20.3.3）
     */
    private static CommunitySearchPostItemResponse toSearchPostItem(CommPostView view) {
        CommStatView stat = view.getStat();
        return CommunitySearchPostItemResponse.builder()
                .postId(view.getPostId())
                .userId(view.getUserId())
                .authorName(view.getAuthorName())
                .authorAvatarUrl(view.getAuthorAvatarUrl())
                .content(view.getContent())
                .images(view.getImages() == null ? List.of() : view.getImages())
                .topics(view.getTopics() == null ? List.of() : view.getTopics())
                .groupId(view.getGroupId() == null ? "" : view.getGroupId())
                .viewCount(stat == null ? 0L : stat.getViewCount())
                .likeCount(stat == null ? 0L : stat.getLikeCount())
                .commentCount(stat == null ? 0L : stat.getCommentCount())
                .createdAt(view.getCreatedAt())
                .build();
    }

    private static CommunityGroupItemResponse toGroupItem(CommGroupView view) {
        return CommunityGroupItemResponse.builder()
                .groupId(view.getGroupId())
                .name(view.getName())
                .groupType(view.getGroupType())
                .avatar(view.getAvatar())
                .description(view.getDescription())
                .memberCount(view.getMemberCount())
                .vehicleSeriesId(view.getVehicleSeriesId())
                .vehicleSeriesName(view.getVehicleSeriesName())
                .build();
    }
}

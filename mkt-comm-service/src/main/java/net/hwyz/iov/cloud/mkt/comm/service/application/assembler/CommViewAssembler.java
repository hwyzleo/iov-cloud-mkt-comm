package net.hwyz.iov.cloud.mkt.comm.service.application.assembler;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBanView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDashboardTrendView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommDashboardView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommNotificationView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPostView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPrivacyView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommProfileView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommReportView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSensitiveWordView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommStatView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommUserRefView;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommDashboardTrend;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostImage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 社区应用层视图装配（显式转换，不泄漏持久化对象）。
 *
 * @author hwyz_leo
 */
public final class CommViewAssembler {

    private CommViewAssembler() {
    }

    /**
     * 帖子视图
     *
     * @param post           帖子（已装配图片/话题/统计）
     * @param imageLimit     图片展示上限（≤0 表示不限制）
     * @param liked          当前用户是否已点赞
     * @param favorited      当前用户是否已收藏
     * @param followed       当前用户是否已关注作者
     * @param originalDeleted 转发原帖是否已删除
     * @return 帖子视图
     */
    public static CommPostView toPostView(CommPost post, int imageLimit, boolean liked,
                                          boolean favorited, boolean followed, boolean originalDeleted) {
        List<String> images = post.getImages() == null ? List.of()
                : post.getImages().stream().map(CommPostImage::getUrl).collect(Collectors.toList());
        if (imageLimit > 0 && images.size() > imageLimit) {
            images = images.subList(0, imageLimit);
        }
        CommPostStat stat = post.getStat() == null ? CommPostStat.empty(post.getPostId()) : post.getStat();
        return CommPostView.builder()
                .postId(post.getPostId())
                .userId(post.getUserId())
                .content(post.getContent())
                .images(images)
                .topics(post.getTopicNames() == null ? List.of() : post.getTopicNames())
                .status(post.getStatus() == null ? null : post.getStatus().name())
                .rejectReason(post.getRejectReason())
                .sensitiveHit(Boolean.TRUE.equals(post.getSensitiveHit()))
                .repostOfPostId(post.getRepostOfPostId())
                .originalDeleted(originalDeleted)
                .stat(toStatView(stat))
                .liked(liked)
                .favorited(favorited)
                .followed(followed)
                .createdAt(post.getCreateTime())
                .updatedAt(post.getModifyTime())
                .build();
    }

    public static CommStatView toStatView(CommPostStat stat) {
        return CommStatView.builder()
                .viewCount(stat.getViewCount() == null ? 0 : stat.getViewCount())
                .likeCount(stat.getLikeCount() == null ? 0 : stat.getLikeCount())
                .commentCount(stat.getCommentCount() == null ? 0 : stat.getCommentCount())
                .favoriteCount(stat.getFavoriteCount() == null ? 0 : stat.getFavoriteCount())
                .shareCount(stat.getShareCount() == null ? 0 : stat.getShareCount())
                .build();
    }

    public static CommCommentView toCommentView(CommComment comment, boolean liked, long replyCount) {
        return CommCommentView.builder()
                .commentId(comment.getCommentId())
                .postId(comment.getPostId())
                .userId(comment.getUserId())
                .content(comment.getContent())
                .rootId(comment.getRootId())
                .parentId(comment.getParentId())
                .replyToUserId(comment.getReplyToUserId())
                .likeCount(comment.getLikeCount() == null ? 0 : comment.getLikeCount())
                .status(comment.getStatus() == null ? null : comment.getStatus().name())
                .liked(liked)
                .replyCount(replyCount)
                .createdAt(comment.getCreateTime())
                .build();
    }

    public static CommTopicView toTopicView(CommTopic topic) {
        return CommTopicView.builder()
                .topicId(topic.getTopicId())
                .name(topic.getName())
                .description(topic.getDescription())
                .icon(topic.getIcon())
                .postCount(topic.getPostCount() == null ? 0 : topic.getPostCount())
                .top(Boolean.TRUE.equals(topic.getTop()))
                .status(topic.getStatus() == null ? null : topic.getStatus().name())
                .createdAt(topic.getCreateTime())
                .build();
    }

    public static CommNotificationView toNotificationView(CommNotification notification) {
        return CommNotificationView.builder()
                .notificationId(notification.getNotificationId())
                .type(notification.getType() == null ? null : notification.getType().name())
                .bizId(notification.getBizId())
                .actorId(notification.getActorId())
                .content(notification.getContent())
                .read(Boolean.TRUE.equals(notification.getRead()))
                .createdAt(notification.getCreateTime())
                .build();
    }

    public static CommReportView toReportView(CommReport report) {
        return CommReportView.builder()
                .reportId(report.getReportId())
                .userId(report.getUserId())
                .targetType(report.getTargetType() == null ? null : report.getTargetType().name())
                .targetId(report.getTargetId())
                .reason(report.getReason())
                .status(report.getStatus() == null ? null : report.getStatus().name())
                .handleResult(report.getHandleResult() == null ? null : report.getHandleResult().name())
                .handleRemark(report.getHandleRemark())
                .handler(report.getHandler())
                .handleTime(report.getHandleTime())
                .createdAt(report.getCreateTime())
                .build();
    }

    public static CommSensitiveWordView toSensitiveWordView(CommSensitiveWord word) {
        return CommSensitiveWordView.builder()
                .word(word.getWord())
                .category(word.getCategory())
                .level(word.getLevel() == null ? null : word.getLevel().name())
                .status(word.getStatus() == null ? null : word.getStatus().name())
                .createdAt(word.getCreateTime())
                .updatedAt(word.getModifyTime())
                .build();
    }

    public static CommBanView toBanView(CommUserBan ban) {
        return CommBanView.builder()
                .banId(ban.getBanId())
                .userId(ban.getUserId())
                .banType(ban.getBanType() == null ? null : ban.getBanType().name())
                .reason(ban.getReason())
                .startTime(ban.getStartTime())
                .endTime(ban.getEndTime())
                .status(ban.getStatus() == null ? null : ban.getStatus().name())
                .build();
    }

    public static CommPrivacyView toPrivacyView(CommUserPrivacy privacy) {
        return CommPrivacyView.builder()
                .profileVisibility(privacy.getProfileVisibility() == null
                        ? null : privacy.getProfileVisibility().name())
                .favoriteVisibility(privacy.getFavoriteVisibility() == null
                        ? null : privacy.getFavoriteVisibility().name())
                .build();
    }

    public static CommProfileView toProfileView(String userId, long postCount, long followerCount,
                                                long followeeCount, long favoriteCount,
                                                CommUserPrivacy privacy,
                                                boolean self, boolean followed) {
        return CommProfileView.builder()
                .userId(userId)
                .postCount(postCount)
                .followerCount(followerCount)
                .followeeCount(followeeCount)
                .favoriteCount(favoriteCount)
                .profileVisibility(privacy.getProfileVisibility() == null
                        ? null : privacy.getProfileVisibility().name())
                .favoriteVisibility(privacy.getFavoriteVisibility() == null
                        ? null : privacy.getFavoriteVisibility().name())
                .self(self)
                .followed(followed)
                .build();
    }

    public static CommUserRefView toUserRefView(String userId) {
        return CommUserRefView.builder().userId(userId).build();
    }

    public static CommDashboardTrendView toTrendView(CommDashboardTrend trend) {
        return CommDashboardTrendView.builder()
                .period(trend.getPeriod())
                .postCount(trend.getPostCount())
                .likeCount(trend.getLikeCount())
                .commentCount(trend.getCommentCount())
                .reportCount(trend.getReportCount())
                .build();
    }

    public static CommDashboardView toDashboardView(CommDashboardStat stat, List<CommDashboardTrend> trends,
                                                    java.time.Instant start, java.time.Instant end) {
        long reviewed = stat.getApprovedCount() + stat.getRejectedCount();
        double rate = reviewed == 0 ? 0D : (double) stat.getApprovedCount() / reviewed;
        return CommDashboardView.builder()
                .periodStart(start)
                .periodEnd(end)
                .postCount(stat.getPostCount())
                .activeUserCount(stat.getActiveUserCount())
                .likeCount(stat.getLikeCount())
                .commentCount(stat.getCommentCount())
                .favoriteCount(stat.getFavoriteCount())
                .shareCount(stat.getShareCount())
                .reportCount(stat.getReportCount())
                .approvedCount(stat.getApprovedCount())
                .rejectedCount(stat.getRejectedCount())
                .approvalRate(Math.round(rate * 10000D) / 10000D)
                .trend(trends.stream().map(CommViewAssembler::toTrendView).collect(Collectors.toList()))
                .build();
    }
}

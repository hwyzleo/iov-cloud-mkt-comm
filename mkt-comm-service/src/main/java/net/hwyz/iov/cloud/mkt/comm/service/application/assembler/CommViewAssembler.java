package net.hwyz.iov.cloud.mkt.comm.service.application.assembler;

import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommBanView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommActivityInteractionView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommCommentView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupMemberView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommGroupView;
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
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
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
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;
import java.time.Instant;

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
     * @param author          作者展示信息（可为 {@code null}：缺失/降级不伪造）
     * @return 帖子视图
     */
    public static CommPostView toPostView(CommPost post, int imageLimit, boolean liked,
                                          boolean favorited, boolean followed, boolean originalDeleted,
                                          CommUserRef author) {
        List<String> images = post.getImages() == null ? List.of()
                : post.getImages().stream().map(CommPostImage::getUrl).collect(Collectors.toList());
        if (imageLimit > 0 && images.size() > imageLimit) {
            images = images.subList(0, imageLimit);
        }
        CommPostStat stat = post.getStat() == null ? CommPostStat.empty(post.getPostId()) : post.getStat();
        return CommPostView.builder()
                .postId(post.getPostId())
                .userId(post.getUserId())
                .authorName(author == null ? null : displayText(author.getNickname()))
                .authorAvatarUrl(author == null ? null : displayText(author.getAvatarUrl()))
                .content(post.getContent())
                .images(images)
                .topics(post.getTopicNames() == null ? List.of() : post.getTopicNames())
                .status(post.getStatus() == null ? null : post.getStatus().name())
                .source(post.getSource() == null ? null : post.getSource().name())
                .rejectReason(post.getRejectReason())
                .sensitiveHit(Boolean.TRUE.equals(post.getSensitiveHit()))
                .repostOfPostId(post.getRepostOfPostId())
                .groupId(post.getGroupId())
                .groupPinned(Boolean.TRUE.equals(post.getGroupPinned()))
                .originalDeleted(originalDeleted)
                .stat(toStatView(stat))
                .liked(liked)
                .favorited(favorited)
                .followed(followed)
                .createdAt(post.getCreateTime())
                .updatedAt(post.getModifyTime())
                .build();
    }

    /**
     * 展示文本归一：空白一律为 {@code null}（MKT-COMM-DSN-CR-005 §17.1：不回退 userId、不返回空串）
     */
    private static String displayText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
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

    public static CommCommentView toCommentView(CommComment comment, boolean liked, long replyCount,
                                                CommUserRef author) {
        return CommCommentView.builder()
                .commentId(comment.getCommentId())
                .bizType(comment.getBizType() == null ? null : comment.getBizType().name())
                .bizId(comment.getBizId())
                .postId(comment.getPostId())
                .userId(comment.getUserId())
                .authorName(author == null ? null : displayText(author.getNickname()))
                .authorAvatarUrl(author == null ? null : displayText(author.getAvatarUrl()))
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

    /**
     * 个人主页视图（US-011 / MKT-COMM-DSN-CR-010）
     *
     * @param userId        目标用户标识
     * @param author        用户展示信息（可为 {@code null}：缺失/降级不伪造）
     * @param postCount     发布数
     * @param followerCount 粉丝数
     * @param followeeCount 关注数
     * @param favoriteCount 收藏数
     * @param privacy       隐私设置
     * @param self          是否本人视角
     * @param followed      当前查看者是否已关注该用户
     * @return 个人主页视图
     */
    public static CommProfileView toProfileView(String userId, CommUserRef author, long postCount,
                                                long followerCount, long followeeCount, long favoriteCount,
                                                CommUserPrivacy privacy,
                                                boolean self, boolean followed) {
        return CommProfileView.builder()
                .userId(userId)
                .nickname(author == null ? null : displayText(author.getNickname()))
                .avatarUrl(author == null ? null : displayText(author.getAvatarUrl()))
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

    /**
     * 用户引用视图（粉丝 / 关注列表 / 搜索用户域，MKT-COMM-DSN-CR-009）
     *
     * @param userId   用户标识
     * @param author   用户展示信息（可为 {@code null}：缺失/降级不伪造）
     * @param followed 当前查看者是否已关注该用户
     * @return 用户引用视图
     */
    public static CommUserRefView toUserRefView(String userId, CommUserRef author, boolean followed) {
        return CommUserRefView.builder()
                .userId(userId)
                .nickname(author == null ? null : displayText(author.getNickname()))
                .avatarUrl(author == null ? null : displayText(author.getAvatarUrl()))
                .followed(followed)
                .build();
    }

    /**
     * 群组视图
     *
     * @param group            群组
     * @param vehicleSeriesName 车系展示名（EDD-MDM 只读，可为空）
     * @param relation         当前用户关系
     * @param pendingRequestId 当前用户待审核申请标识
     * @param mutedUntil       当前用户群禁言截止时间
     * @return 群组视图
     */
    public static CommGroupView toGroupView(CommGroup group, String vehicleSeriesName, String relation,
                                            String pendingRequestId, Instant mutedUntil) {
        return CommGroupView.builder()
                .groupId(group.getGroupId())
                .name(group.getName())
                .groupType(group.getGroupType() == null ? null : group.getGroupType().name())
                .vehicleSeriesId(group.getVehicleSeriesId())
                .vehicleSeriesName(vehicleSeriesName)
                .description(group.getDescription())
                .avatar(group.getAvatar())
                .joinMode(group.getJoinMode() == null ? null : group.getJoinMode().name())
                .memberLimit(group.getMemberLimit() == null ? 0 : group.getMemberLimit())
                .memberCount(group.getMemberCount() == null ? 0 : group.getMemberCount())
                .ownerId(group.getOwnerId())
                .status(group.getStatus() == null ? null : group.getStatus().name())
                .relation(relation)
                .pendingRequestId(pendingRequestId)
                .mutedUntil(mutedUntil)
                .createdAt(group.getCreateTime())
                .updatedAt(group.getModifyTime())
                .build();
    }

    /**
     * 群成员视图
     *
     * @param member 成员
     * @param now    当前时间（判定禁言是否生效）
     * @return 成员视图
     */
    public static CommGroupMemberView toGroupMemberView(CommGroupMember member, Instant now) {
        return CommGroupMemberView.builder()
                .memberId(member.getMemberId())
                .userId(member.getUserId())
                .role(member.getRole() == null ? null : member.getRole().name())
                .status(member.getStatus() == null ? null : member.getStatus().name())
                .muted(member.muted(now))
                .mutedUntil(member.getMutedUntil())
                .joinedAt(member.getJoinedAt())
                .build();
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
                .activityInteraction(CommActivityInteractionView.builder()
                        .commentCount(stat.getActivityCommentCount())
                        .likeCount(stat.getActivityLikeCount())
                        .build())
                .trend(trends.stream().map(CommViewAssembler::toTrendView).collect(Collectors.toList()))
                .build();
    }
}

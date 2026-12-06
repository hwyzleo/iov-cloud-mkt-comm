package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostImage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommCommentPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommNotificationPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostImagePo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostStatPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommReportPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommSensitiveWordPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommTopicPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommUserBanPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommUserPrivacyPo;

/**
 * 社区领域对象与持久化对象显式转换。
 * <p>
 * 跨层使用显式转换，不把 PO 泄漏到领域/应用层；枚举以名称存储，空值保持 null；
 * 布尔语义字段（置顶 / 已读）以 0/1 落库。
 *
 * @author hwyz_leo
 */
public final class CommConverter {

    private CommConverter() {
    }

    public static CommPostPo fromDomain(CommPost domain) {
        CommPostPo po = new CommPostPo();
        po.setId(domain.getId());
        po.setPostId(domain.getPostId());
        po.setUserId(domain.getUserId());
        po.setContent(domain.getContent());
        po.setRepostOfPostId(domain.getRepostOfPostId());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setPreOfflineStatus(domain.getPreOfflineStatus() == null ? null : domain.getPreOfflineStatus().name());
        po.setSensitiveHit(Boolean.TRUE.equals(domain.getSensitiveHit()) ? 1 : 0);
        po.setReviewUser(domain.getReviewUser());
        po.setReviewTime(domain.getReviewTime());
        po.setRejectReason(domain.getRejectReason());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommPost toDomain(CommPostPo po) {
        return CommPost.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .postId(po.getPostId())
                .userId(po.getUserId())
                .content(po.getContent())
                .repostOfPostId(po.getRepostOfPostId())
                .status(po.getStatus() == null ? null : PostStatus.valueOf(po.getStatus()))
                .preOfflineStatus(po.getPreOfflineStatus() == null ? null : PostStatus.valueOf(po.getPreOfflineStatus()))
                .sensitiveHit(po.getSensitiveHit() != null && po.getSensitiveHit() == 1)
                .reviewUser(po.getReviewUser())
                .reviewTime(po.getReviewTime())
                .rejectReason(po.getRejectReason())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommPostImagePo fromDomain(CommPostImage domain) {
        CommPostImagePo po = new CommPostImagePo();
        po.setId(domain.getId());
        po.setPostId(domain.getPostId());
        po.setUrl(domain.getUrl());
        po.setSortNo(domain.getSortNo());
        return po;
    }

    public static CommPostImage toDomain(CommPostImagePo po) {
        return CommPostImage.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .postId(po.getPostId())
                .url(po.getUrl())
                .sortNo(po.getSortNo() == null ? 0 : po.getSortNo())
                .build();
    }

    public static CommTopicPo fromDomain(CommTopic domain) {
        CommTopicPo po = new CommTopicPo();
        po.setId(domain.getId());
        po.setTopicId(domain.getTopicId());
        po.setName(domain.getName());
        po.setDescription(domain.getDescription());
        po.setIcon(domain.getIcon());
        po.setPostCount(domain.getPostCount());
        po.setIsTop(Boolean.TRUE.equals(domain.getTop()) ? 1 : 0);
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommTopic toDomain(CommTopicPo po) {
        return CommTopic.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .topicId(po.getTopicId())
                .name(po.getName())
                .description(po.getDescription())
                .icon(po.getIcon())
                .postCount(po.getPostCount() == null ? 0 : po.getPostCount())
                .top(po.getIsTop() != null && po.getIsTop() == 1)
                .status(po.getStatus() == null ? null : TopicStatus.valueOf(po.getStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommCommentPo fromDomain(CommComment domain) {
        CommCommentPo po = new CommCommentPo();
        po.setId(domain.getId());
        po.setCommentId(domain.getCommentId());
        po.setPostId(domain.getPostId());
        po.setUserId(domain.getUserId());
        po.setContent(domain.getContent());
        po.setRootId(domain.getRootId());
        po.setParentId(domain.getParentId());
        po.setReplyToUserId(domain.getReplyToUserId());
        po.setLikeCount(domain.getLikeCount());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setSensitiveHit(Boolean.TRUE.equals(domain.getSensitiveHit()) ? 1 : 0);
        po.setPreOfflineStatus(domain.getPreOfflineStatus() == null ? null : domain.getPreOfflineStatus().name());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommComment toDomain(CommCommentPo po) {
        return CommComment.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .commentId(po.getCommentId())
                .postId(po.getPostId())
                .userId(po.getUserId())
                .content(po.getContent())
                .rootId(po.getRootId())
                .parentId(po.getParentId())
                .replyToUserId(po.getReplyToUserId())
                .likeCount(po.getLikeCount() == null ? 0L : po.getLikeCount())
                .status(po.getStatus() == null ? null : CommentStatus.valueOf(po.getStatus()))
                .sensitiveHit(po.getSensitiveHit() != null && po.getSensitiveHit() == 1)
                .preOfflineStatus(po.getPreOfflineStatus() == null ? null : CommentStatus.valueOf(po.getPreOfflineStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommNotificationPo fromDomain(CommNotification domain) {
        CommNotificationPo po = new CommNotificationPo();
        po.setId(domain.getId());
        po.setNotificationId(domain.getNotificationId());
        po.setUserId(domain.getUserId());
        po.setType(domain.getType() == null ? null : domain.getType().name());
        po.setBizId(domain.getBizId());
        po.setActorId(domain.getActorId());
        po.setContent(domain.getContent());
        po.setIsRead(Boolean.TRUE.equals(domain.getRead()) ? 1 : 0);
        po.setCreateTime(domain.getCreateTime());
        return po;
    }

    public static CommNotification toDomain(CommNotificationPo po) {
        return CommNotification.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .notificationId(po.getNotificationId())
                .userId(po.getUserId())
                .type(po.getType() == null ? null : NotificationType.valueOf(po.getType()))
                .bizId(po.getBizId())
                .actorId(po.getActorId())
                .content(po.getContent())
                .read(po.getIsRead() != null && po.getIsRead() == 1)
                .createTime(po.getCreateTime())
                .build();
    }

    public static CommReportPo fromDomain(CommReport domain) {
        CommReportPo po = new CommReportPo();
        po.setId(domain.getId());
        po.setReportId(domain.getReportId());
        po.setUserId(domain.getUserId());
        po.setTargetType(domain.getTargetType() == null ? null : domain.getTargetType().name());
        po.setTargetId(domain.getTargetId());
        po.setReason(domain.getReason());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setHandleResult(domain.getHandleResult() == null ? null : domain.getHandleResult().name());
        po.setHandleRemark(domain.getHandleRemark());
        po.setHandler(domain.getHandler());
        po.setHandleTime(domain.getHandleTime());
        po.setCreateTime(domain.getCreateTime());
        return po;
    }

    public static CommReport toDomain(CommReportPo po) {
        return CommReport.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .reportId(po.getReportId())
                .userId(po.getUserId())
                .targetType(po.getTargetType() == null ? null : TargetType.valueOf(po.getTargetType()))
                .targetId(po.getTargetId())
                .reason(po.getReason())
                .status(po.getStatus() == null ? null : ReportStatus.valueOf(po.getStatus()))
                .handleResult(po.getHandleResult() == null ? null : ReportHandleResult.valueOf(po.getHandleResult()))
                .handleRemark(po.getHandleRemark())
                .handler(po.getHandler())
                .handleTime(po.getHandleTime())
                .createTime(po.getCreateTime())
                .build();
    }

    public static CommSensitiveWordPo fromDomain(CommSensitiveWord domain) {
        CommSensitiveWordPo po = new CommSensitiveWordPo();
        po.setId(domain.getId());
        po.setWord(domain.getWord());
        po.setCategory(domain.getCategory());
        po.setLevel(domain.getLevel() == null ? null : domain.getLevel().name());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommSensitiveWord toDomain(CommSensitiveWordPo po) {
        return CommSensitiveWord.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .word(po.getWord())
                .category(po.getCategory())
                .level(po.getLevel() == null ? null : SensitiveLevel.valueOf(po.getLevel()))
                .status(po.getStatus() == null ? null : EnabledStatus.valueOf(po.getStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommUserBanPo fromDomain(CommUserBan domain) {
        CommUserBanPo po = new CommUserBanPo();
        po.setId(domain.getId());
        po.setBanId(domain.getBanId());
        po.setUserId(domain.getUserId());
        po.setBanType(domain.getBanType() == null ? null : domain.getBanType().name());
        po.setReason(domain.getReason());
        po.setStartTime(domain.getStartTime());
        po.setEndTime(domain.getEndTime());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommUserBan toDomain(CommUserBanPo po) {
        return CommUserBan.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .banId(po.getBanId())
                .userId(po.getUserId())
                .banType(po.getBanType() == null ? null : BanType.valueOf(po.getBanType()))
                .reason(po.getReason())
                .startTime(po.getStartTime())
                .endTime(po.getEndTime())
                .status(po.getStatus() == null ? null : BanStatus.valueOf(po.getStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommUserPrivacyPo fromDomain(CommUserPrivacy domain) {
        CommUserPrivacyPo po = new CommUserPrivacyPo();
        po.setId(domain.getId());
        po.setUserId(domain.getUserId());
        po.setProfileVisibility(domain.getProfileVisibility() == null ? null : domain.getProfileVisibility().name());
        po.setFavoriteVisibility(domain.getFavoriteVisibility() == null ? null : domain.getFavoriteVisibility().name());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommUserPrivacy toDomain(CommUserPrivacyPo po) {
        return CommUserPrivacy.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .userId(po.getUserId())
                .profileVisibility(po.getProfileVisibility() == null ? null : ProfileVisibility.valueOf(po.getProfileVisibility()))
                .favoriteVisibility(po.getFavoriteVisibility() == null ? null : FavoriteVisibility.valueOf(po.getFavoriteVisibility()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommPostStatPo fromDomain(CommPostStat domain) {
        CommPostStatPo po = new CommPostStatPo();
        po.setPostId(domain.getPostId());
        po.setViewCount(domain.getViewCount());
        po.setLikeCount(domain.getLikeCount());
        po.setCommentCount(domain.getCommentCount());
        po.setFavoriteCount(domain.getFavoriteCount());
        po.setShareCount(domain.getShareCount());
        return po;
    }

    public static CommPostStat toDomain(CommPostStatPo po) {
        return CommPostStat.builder()
                .postId(po.getPostId())
                .viewCount(po.getViewCount() == null ? 0L : po.getViewCount())
                .likeCount(po.getLikeCount() == null ? 0L : po.getLikeCount())
                .commentCount(po.getCommentCount() == null ? 0L : po.getCommentCount())
                .favoriteCount(po.getFavoriteCount() == null ? 0L : po.getFavoriteCount())
                .shareCount(po.getShareCount() == null ? 0L : po.getShareCount())
                .build();
    }
}

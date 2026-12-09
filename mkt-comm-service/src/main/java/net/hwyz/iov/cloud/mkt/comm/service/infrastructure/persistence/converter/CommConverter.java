package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.NotificationType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostSource;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommNotification;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommInteractionStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostImage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostStat;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommReport;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommCommentPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommGroupJoinRequestPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommGroupMemberPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommGroupPo;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommInteractionStatPo;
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
        po.setGroupId(domain.getGroupId() == null ? "" : domain.getGroupId());
        po.setGroupPinned(Boolean.TRUE.equals(domain.getGroupPinned()) ? 1 : 0);
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setSource(domain.getSource() == null ? PostSource.USER.name() : domain.getSource().name());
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
                .groupId(po.getGroupId())
                .groupPinned(po.getGroupPinned() != null && po.getGroupPinned() == 1)
                .status(po.getStatus() == null ? null : PostStatus.valueOf(po.getStatus()))
                .source(po.getSource() == null ? PostSource.USER : PostSource.valueOf(po.getSource()))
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
        CommComment normalized = domain.normalizeTarget();
        CommCommentPo po = new CommCommentPo();
        po.setId(normalized.getId());
        po.setCommentId(normalized.getCommentId());
        po.setBizType(normalized.getBizType() == null ? null : normalized.getBizType().name());
        po.setBizId(normalized.getBizId());
        // 过渡期兼容列：仅 POST 回填 post_id，其它 bizType 写 NULL（MKT-COMM-DSN-CR-007 §19.2）
        po.setPostId(normalized.getBizType() == BizType.POST ? normalized.getBizId() : null);
        po.setUserId(normalized.getUserId());
        po.setContent(normalized.getContent());
        po.setRootId(normalized.getRootId());
        po.setParentId(normalized.getParentId());
        po.setReplyToUserId(normalized.getReplyToUserId());
        po.setLikeCount(normalized.getLikeCount());
        po.setStatus(normalized.getStatus() == null ? null : normalized.getStatus().name());
        po.setSensitiveHit(Boolean.TRUE.equals(normalized.getSensitiveHit()) ? 1 : 0);
        po.setPreOfflineStatus(normalized.getPreOfflineStatus() == null ? null
                : normalized.getPreOfflineStatus().name());
        po.setCreateBy(normalized.getCreateBy());
        po.setCreateTime(normalized.getCreateTime());
        po.setModifyBy(normalized.getModifyBy());
        po.setModifyTime(normalized.getModifyTime());
        return po;
    }

    public static CommComment toDomain(CommCommentPo po) {
        BizType bizType = po.getBizType() == null ? null : BizType.valueOf(po.getBizType());
        return CommComment.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .commentId(po.getCommentId())
                .bizType(bizType)
                .bizId(po.getBizId())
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

    public static CommInteractionStat toDomain(CommInteractionStatPo po) {
        return CommInteractionStat.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .bizType(po.getBizType() == null ? null : BizType.valueOf(po.getBizType()))
                .bizId(po.getBizId())
                .likeCount(po.getLikeCount() == null ? 0L : po.getLikeCount())
                .commentCount(po.getCommentCount() == null ? 0L : po.getCommentCount())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommGroupPo fromDomain(CommGroup domain) {
        CommGroupPo po = new CommGroupPo();
        po.setId(domain.getId());
        po.setGroupId(domain.getGroupId());
        po.setName(domain.getName());
        po.setGroupType(domain.getGroupType() == null ? null : domain.getGroupType().name());
        po.setVehicleSeriesId(domain.getVehicleSeriesId());
        po.setDescription(domain.getDescription());
        po.setAvatar(domain.getAvatar());
        po.setJoinMode(domain.getJoinMode() == null ? null : domain.getJoinMode().name());
        po.setMemberLimit(domain.getMemberLimit());
        po.setMemberCount(domain.getMemberCount());
        po.setOwnerId(domain.getOwnerId());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommGroup toDomain(CommGroupPo po) {
        return CommGroup.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .groupId(po.getGroupId())
                .name(po.getName())
                .groupType(po.getGroupType() == null ? null : GroupType.valueOf(po.getGroupType()))
                .vehicleSeriesId(po.getVehicleSeriesId())
                .description(po.getDescription())
                .avatar(po.getAvatar())
                .joinMode(po.getJoinMode() == null ? null : GroupJoinMode.valueOf(po.getJoinMode()))
                .memberLimit(po.getMemberLimit() == null ? 0 : po.getMemberLimit())
                .memberCount(po.getMemberCount() == null ? 0 : po.getMemberCount())
                .ownerId(po.getOwnerId())
                .status(po.getStatus() == null ? null : GroupStatus.valueOf(po.getStatus()))
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommGroupMemberPo fromDomain(CommGroupMember domain) {
        CommGroupMemberPo po = new CommGroupMemberPo();
        po.setId(domain.getId());
        po.setMemberId(domain.getMemberId());
        po.setGroupId(domain.getGroupId());
        po.setUserId(domain.getUserId());
        po.setRole(domain.getRole() == null ? null : domain.getRole().name());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setMutedUntil(domain.getMutedUntil());
        po.setJoinedAt(domain.getJoinedAt());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommGroupMember toDomain(CommGroupMemberPo po) {
        return CommGroupMember.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .memberId(po.getMemberId())
                .groupId(po.getGroupId())
                .userId(po.getUserId())
                .role(po.getRole() == null ? null : GroupMemberRole.valueOf(po.getRole()))
                .status(po.getStatus() == null ? null : GroupMemberStatus.valueOf(po.getStatus()))
                .mutedUntil(po.getMutedUntil())
                .joinedAt(po.getJoinedAt())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }

    public static CommGroupJoinRequestPo fromDomain(CommGroupJoinRequest domain) {
        CommGroupJoinRequestPo po = new CommGroupJoinRequestPo();
        po.setId(domain.getId());
        po.setRequestId(domain.getRequestId());
        po.setGroupId(domain.getGroupId());
        po.setUserId(domain.getUserId());
        po.setStatus(domain.getStatus() == null ? null : domain.getStatus().name());
        po.setApplyReason(domain.getApplyReason());
        po.setHandler(domain.getHandler());
        po.setHandleTime(domain.getHandleTime());
        po.setCreateBy(domain.getCreateBy());
        po.setCreateTime(domain.getCreateTime());
        po.setModifyBy(domain.getModifyBy());
        po.setModifyTime(domain.getModifyTime());
        return po;
    }

    public static CommGroupJoinRequest toDomain(CommGroupJoinRequestPo po) {
        return CommGroupJoinRequest.builder()
                .id(po.getId() == null ? 0L : po.getId())
                .requestId(po.getRequestId())
                .groupId(po.getGroupId())
                .userId(po.getUserId())
                .status(po.getStatus() == null ? null : GroupJoinRequestStatus.valueOf(po.getStatus()))
                .applyReason(po.getApplyReason())
                .handler(po.getHandler())
                .handleTime(po.getHandleTime())
                .createBy(po.getCreateBy())
                .createTime(po.getCreateTime())
                .modifyBy(po.getModifyBy())
                .modifyTime(po.getModifyTime())
                .build();
    }
}

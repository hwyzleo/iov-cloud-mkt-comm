package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.assembler;

import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommAssetUploadRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommBanRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommBatchReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommCommentBatchReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommCommentCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommFavoriteRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommFollowRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupJoinApplyRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupJoinHandleRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupMuteRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupTransferRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommGroupUpdateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommHandleReportRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommLikeRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommNotificationReadRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommOperatorPostRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPostCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPostUpdateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommPrivacyRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommReportCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommReviewRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommSensitiveWordRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommTopicCreateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request.CommTopicUpdateRequest;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommAssetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommBanCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentBatchReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommCommentCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFavoriteCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommFollowCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommGroupActionCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommGroupCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommNotificationReadCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommOperatorPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPostCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommPrivacyCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReportCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommReviewCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommSensitiveWordCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTargetCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTopicCmd;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ReportHandleResult;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import org.springframework.util.StringUtils;

/**
 * 社区 Web 层显式转换（请求 VO → 应用命令）。
 *
 * @author hwyz_leo
 */
public final class CommWebAssembler {

    private CommWebAssembler() {
    }

    public static CommPostCmd toCreateCmd(CommPostCreateRequest request, String userId) {
        return CommPostCmd.builder()
                .content(request.getContent())
                .images(request.getImages())
                .operator(userId)
                .build();
    }

    public static CommPostCmd toRepostCmd(String postId, CommPostCreateRequest request, String userId) {
        return CommPostCmd.builder()
                .postId(postId)
                .content(request.getContent())
                .images(request.getImages())
                .repostOfPostId(postId)
                .operator(userId)
                .build();
    }

    public static CommPostCmd toUpdateCmd(String postId, CommPostUpdateRequest request, String userId) {
        return CommPostCmd.builder()
                .postId(postId)
                .content(request.getContent())
                .images(request.getImages())
                .operator(userId)
                .build();
    }

    public static CommOperatorPostCmd toOperatorCreateCmd(CommOperatorPostRequest request, String operator) {
        return CommOperatorPostCmd.builder()
                .authorUserId(request.getAuthorUserId())
                .content(request.getContent())
                .images(request.getImages())
                .repostOfPostId(request.getRepostOfPostId())
                .groupId(request.getGroupId())
                .operator(operator)
                .build();
    }

    public static CommOperatorPostCmd toOperatorUpdateCmd(String postId, CommOperatorPostRequest request,
                                                          String operator) {
        return CommOperatorPostCmd.builder()
                .postId(postId)
                .authorUserId(request.getAuthorUserId())
                .content(request.getContent())
                .images(request.getImages())
                .operator(operator)
                .build();
    }

    public static CommGroupCmd toGroupCmd(CommGroupCreateRequest request, String operator) {
        return CommGroupCmd.builder()
                .name(request.getName())
                .groupType(CommGuard.parseEnum(request.getGroupType(), GroupType.class, null, "groupType"))
                .vehicleSeriesId(request.getVehicleSeriesId())
                .description(request.getDescription())
                .avatar(request.getAvatar())
                .joinMode(CommGuard.parseEnum(request.getJoinMode(), GroupJoinMode.class, null, "joinMode"))
                .memberLimit(request.getMemberLimit())
                .ownerId(request.getOwnerId())
                .operator(operator)
                .build();
    }

    public static CommGroupCmd toGroupCmd(String groupId, CommGroupUpdateRequest request, String operator) {
        return CommGroupCmd.builder()
                .groupId(groupId)
                .name(request.getName())
                .groupType(CommGuard.parseEnum(request.getGroupType(), GroupType.class, null, "groupType"))
                .vehicleSeriesId(request.getVehicleSeriesId())
                .description(request.getDescription())
                .avatar(request.getAvatar())
                .joinMode(CommGuard.parseEnum(request.getJoinMode(), GroupJoinMode.class, null, "joinMode"))
                .memberLimit(request.getMemberLimit())
                .operator(operator)
                .build();
    }

    public static CommGroupActionCmd toJoinCmd(String groupId, CommGroupJoinApplyRequest request, String userId) {
        return CommGroupActionCmd.builder()
                .groupId(groupId)
                .reason(request == null ? null : request.getApplyReason())
                .operator(userId)
                .build();
    }

    public static CommGroupActionCmd toTargetCmd(String groupId, String targetUserId, String userId) {
        return CommGroupActionCmd.builder()
                .groupId(groupId)
                .targetUserId(targetUserId)
                .operator(userId)
                .build();
    }

    public static CommGroupActionCmd toMuteCmd(String groupId, String targetUserId,
                                               CommGroupMuteRequest request, String userId) {
        return CommGroupActionCmd.builder()
                .groupId(groupId)
                .targetUserId(targetUserId)
                .durationMinutes(request.getDurationMinutes())
                .operator(userId)
                .build();
    }

    public static CommGroupActionCmd toTransferCmd(String groupId, CommGroupTransferRequest request,
                                                   String userId) {
        return CommGroupActionCmd.builder()
                .groupId(groupId)
                .targetUserId(request.getTargetUserId())
                .operator(userId)
                .build();
    }

    public static CommGroupActionCmd toHandleCmd(String groupId, String requestId,
                                                 CommGroupJoinHandleRequest request, String userId) {
        return CommGroupActionCmd.builder()
                .groupId(groupId)
                .requestId(requestId)
                .approved(request.getApproved())
                .reason(request.getReason())
                .operator(userId)
                .build();
    }

    public static CommCommentCmd toCmd(CommCommentCreateRequest request, String userId) {
        return CommCommentCmd.builder()
                .bizType(StringUtils.hasText(request.getBizType())
                        ? CommGuard.parseEnum(request.getBizType(), BizType.class, null, "bizType")
                        : null)
                .bizId(request.getBizId())
                .postId(request.getPostId())
                .content(request.getContent())
                .parentId(request.getParentId())
                .operator(userId)
                .build();
    }

    public static CommCommentBatchReviewCmd toCmd(CommCommentBatchReviewRequest request, String operator) {
        return CommCommentBatchReviewCmd.builder()
                .commentIds(request.getCommentIds())
                .approved(request.getApproved())
                .reason(request.getReason())
                .operator(operator)
                .build();
    }

    public static CommTargetCmd toCmd(CommLikeRequest request, String userId) {
        return CommTargetCmd.builder()
                .targetType(CommGuard.parseEnum(request.getTargetType(), TargetType.class, null, "targetType"))
                .targetId(request.getTargetId())
                .operator(userId)
                .build();
    }

    public static CommFollowCmd toCmd(CommFollowRequest request, String userId) {
        return CommFollowCmd.builder()
                .targetUserId(request.getTargetUserId())
                .operator(userId)
                .build();
    }

    public static CommFavoriteCmd toCmd(CommFavoriteRequest request, String userId) {
        return CommFavoriteCmd.builder()
                .postId(request.getPostId())
                .operator(userId)
                .build();
    }

    public static CommReportCmd toCmd(CommReportCreateRequest request, String userId) {
        return CommReportCmd.builder()
                .targetType(CommGuard.parseEnum(request.getTargetType(), TargetType.class, null, "targetType"))
                .targetId(request.getTargetId())
                .reason(request.getReason())
                .operator(userId)
                .build();
    }

    public static CommPrivacyCmd toCmd(CommPrivacyRequest request, String userId) {
        return CommPrivacyCmd.builder()
                .profileVisibility(CommGuard.parseEnum(request.getProfileVisibility(),
                        ProfileVisibility.class, null, "profileVisibility"))
                .favoriteVisibility(CommGuard.parseEnum(request.getFavoriteVisibility(),
                        FavoriteVisibility.class, null, "favoriteVisibility"))
                .operator(userId)
                .build();
    }

    public static CommReviewCmd toCmd(String targetId, CommReviewRequest request, String operator) {
        return CommReviewCmd.builder()
                .targetId(targetId)
                .approved(request.getApproved())
                .reason(request.getReason())
                .operator(operator)
                .build();
    }

    public static CommReviewCmd toCmd(CommBatchReviewRequest request, String operator) {
        return CommReviewCmd.builder()
                .targetIds(request.getPostIds())
                .approved(request.getApproved())
                .reason(request.getReason())
                .operator(operator)
                .build();
    }

    public static CommReportCmd toHandleCmd(String reportId, CommHandleReportRequest request, String operator) {
        return CommReportCmd.builder()
                .reportId(reportId)
                .handleResult(CommGuard.parseEnum(request.getHandleResult(),
                        ReportHandleResult.class, null, "handleResult"))
                .handleRemark(request.getHandleRemark())
                .operator(operator)
                .build();
    }

    public static CommBanCmd toCmd(String userId, CommBanRequest request, String operator) {
        return CommBanCmd.builder()
                .userId(userId)
                .banType(CommGuard.parseEnum(request.getBanType(), BanType.class, null, "banType"))
                .reason(request.getReason())
                .endTime(request.getEndTime())
                .operator(operator)
                .build();
    }

    public static CommTopicCmd toCmd(CommTopicCreateRequest request, String operator) {
        return CommTopicCmd.builder()
                .name(request.getName())
                .description(request.getDescription())
                .icon(request.getIcon())
                .top(request.getTop())
                .status(CommGuard.parseEnum(request.getStatus(), TopicStatus.class,
                        TopicStatus.NORMAL, "status"))
                .operator(operator)
                .build();
    }

    public static CommTopicCmd toCmd(String topicId, CommTopicUpdateRequest request, String operator) {
        return CommTopicCmd.builder()
                .topicId(topicId)
                .name(request.getName())
                .description(request.getDescription())
                .icon(request.getIcon())
                .top(request.getTop())
                .status(CommGuard.parseEnum(request.getStatus(), TopicStatus.class, null, "status"))
                .operator(operator)
                .build();
    }

    public static CommSensitiveWordCmd toCmd(CommSensitiveWordRequest request, String operator) {
        return CommSensitiveWordCmd.builder()
                .word(request.getWord())
                .category(request.getCategory())
                .level(CommGuard.parseEnum(request.getLevel(), SensitiveLevel.class,
                        SensitiveLevel.MANUAL, "level"))
                .status(CommGuard.parseEnum(request.getStatus(), EnabledStatus.class,
                        EnabledStatus.ENABLED, "status"))
                .operator(operator)
                .build();
    }

    public static CommSensitiveWordCmd toUpdateCmd(String word, CommSensitiveWordRequest request,
                                                   String operator) {
        return CommSensitiveWordCmd.builder()
                .word(word)
                .category(request.getCategory())
                .level(CommGuard.parseEnum(request.getLevel(), SensitiveLevel.class, null, "level"))
                .status(CommGuard.parseEnum(request.getStatus(), EnabledStatus.class, null, "status"))
                .operator(operator)
                .build();
    }

    public static CommNotificationReadCmd toCmd(CommNotificationReadRequest request, String userId) {
        return CommNotificationReadCmd.builder()
                .notificationIds(request.getNotificationIds())
                .readAll(request.isReadAll())
                .operator(userId)
                .build();
    }

    public static CommAssetCmd toCmd(CommAssetUploadRequest request) {
        return CommAssetCmd.builder()
                .originalFilename(request.getOriginalFilename())
                .contentType(request.getContentType())
                .size(request.getSize())
                .build();
    }
}

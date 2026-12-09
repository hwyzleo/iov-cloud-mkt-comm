package net.hwyz.iov.cloud.mkt.comm.service.application.interaction;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommCommentAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.ReportTargetHandler;
import org.springframework.stereotype.Component;

/**
 * 评论举报目标处理器（US-015 / US-021）。
 * <p>
 * MKT-COMM-DSN-CR-007：活动评论按 {@code COMMENT} 受理，下架时由评论应用服务按
 * {@code comment.bizType} 回减对应统计（活动评论 → comm_interaction_stat），不影响帖子计数。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class CommentReportTargetHandler implements ReportTargetHandler {

    private final CommCommentAppService commentAppService;

    @Override
    public TargetType targetType() {
        return TargetType.COMMENT;
    }

    @Override
    public String ownerOf(String targetId) {
        return commentAppService.requireComment(targetId).getUserId();
    }

    @Override
    public void offline(String targetId, String operator) {
        commentAppService.offline(targetId, operator);
    }
}

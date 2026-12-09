package net.hwyz.iov.cloud.mkt.comm.service.application.interaction;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.application.service.CommPostAppService;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.ReportTargetHandler;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import org.springframework.stereotype.Component;

/**
 * 帖子举报目标处理器（US-015 / US-021）。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class PostReportTargetHandler implements ReportTargetHandler {

    private final CommPostRepository postRepository;

    private final CommPostAppService postAppService;

    @Override
    public TargetType targetType() {
        return TargetType.POST;
    }

    @Override
    public String ownerOf(String targetId) {
        CommPost post = postRepository.findByPostId(targetId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                        "帖子不存在: " + targetId));
        if (!post.getStatus().visible()) {
            throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "帖子不可见: " + targetId);
        }
        return post.getUserId();
    }

    @Override
    public void offline(String targetId, String operator) {
        postAppService.offline(targetId, operator);
    }
}

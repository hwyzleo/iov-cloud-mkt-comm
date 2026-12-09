package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.interaction;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionAction;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTarget;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.InteractionTargetGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 帖子互动目标网关（post 子域作为目标提供方）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.4：interaction 子域不直接依赖帖子模型，帖子可见性、群内写权限
 * 全部在本实现内完成；帖子目标恒「可评论 + 可点赞」，开关语义由活动专属。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class PostInteractionTargetGateway implements InteractionTargetGateway {

    private final CommPostRepository postRepository;
    private final CommGroupPolicy groupPolicy;

    @Override
    public BizType bizType() {
        return BizType.POST;
    }

    @Override
    public InteractionTarget validate(String bizId, String userId, InteractionAction action) {
        CommPost post = requireVisiblePost(bizId);
        if (action == InteractionAction.COMMENT && post.inGroup()) {
            // 群内帖子评论：要求群成员且未被群禁言（既有一致口径，MKT-COMM-DSN-CR-002 US-031）
            groupPolicy.requireCanPublishInGroup(post.getGroupId(), userId);
        }
        return InteractionTarget.of(BizType.POST, bizId, post.getUserId(), true, true);
    }

    @Override
    public String ownerId(String bizId) {
        return requireVisiblePost(bizId).getUserId();
    }

    @Override
    public void requireReadable(String bizId) {
        requireVisiblePost(bizId);
    }

    @Override
    public Optional<InteractionTarget> snapshot(String bizId) {
        return postRepository.findByPostId(bizId)
                .filter(post -> post.getStatus().visible())
                .map(post -> InteractionTarget.of(BizType.POST, bizId, post.getUserId(), true, true));
    }

    private CommPost requireVisiblePost(String postId) {
        CommPost post = postRepository.findByPostId(postId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_POST_NOT_FOUND,
                        "帖子不存在: " + postId));
        if (!post.getStatus().visible()) {
            throw new CommException(CommErrorCode.COMM_POST_NOT_FOUND, "帖子不可见: " + postId);
        }
        return post;
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 互动目标计数视图（手机端展示点赞数/评论数，MKT-COMM-DSN-CR-007 §19.5.2）。
 * <p>
 * {@code commentable} / {@code likeable} 对活动目标返回缓存快照或 {@code null}
 * （读路径不调用 mkt-cms，客户端按「未知」处理并以写路径错误兜底）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommInteractionStatView {

    private String bizType;

    private String bizId;

    private long likeCount;

    private long commentCount;

    /**
     * 当前用户是否已点赞（匿名恒为 false）
     */
    private boolean liked;

    private Boolean commentable;

    private Boolean likeable;
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * mkt-cms 活动互动目标响应（服务间契约，非 ApiResponse 信封）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5：{@code exists=false} 表示活动不存在；{@code interactable=false}
 * 表示已下线/未开始/已结束/对应开关关闭；{@code commentable} / {@code likeable} 分别表达开关。
 * 字段使用包装类型以便对「字段缺失」保持宽容（缺失按 {@code false} 处理，fail-closed）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CmsActivityTargetResponse {

    /**
     * 活动标识
     */
    private String activityId;

    /**
     * 是否存在
     */
    private Boolean exists;

    /**
     * 是否可互动（未下线、已开始、未结束）
     */
    private Boolean interactable;

    /**
     * 是否允许评论
     */
    private Boolean commentable;

    /**
     * 是否允许点赞
     */
    private Boolean likeable;

    /**
     * 活动状态（CMS 侧枚举，comm 仅透传展示）
     */
    private String status;

    /**
     * 开始时间（CMS 侧 ISO-8601 字符串，comm 仅透传）
     */
    private String startAt;

    /**
     * 结束时间（CMS 侧 ISO-8601 字符串，comm 仅透传）
     */
    private String endAt;

    /**
     * 是否存在（缺失按 false）
     *
     * @return 是否存在
     */
    public boolean existsOrDefault() {
        return Boolean.TRUE.equals(exists);
    }

    /**
     * 是否可互动（缺失按 false）
     *
     * @return 是否可互动
     */
    public boolean interactableOrDefault() {
        return Boolean.TRUE.equals(interactable);
    }

    /**
     * 是否允许评论（缺失按 false）
     *
     * @return 是否允许评论
     */
    public boolean commentableOrDefault() {
        return Boolean.TRUE.equals(commentable);
    }

    /**
     * 是否允许点赞（缺失按 false）
     *
     * @return 是否允许点赞
     */
    public boolean likeableOrDefault() {
        return Boolean.TRUE.equals(likeable);
    }
}

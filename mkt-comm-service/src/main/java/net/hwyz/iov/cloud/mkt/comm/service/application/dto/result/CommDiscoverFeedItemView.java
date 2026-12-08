package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 探索页信息流条目视图（帖子摘要 + 作者展示信息）。
 * <p>
 * MKT-COMM-DSN-CR-004 §4.1：作者昵称/头像是探索页（供 mkt-cms 编排）的展示增强，
 * 以组合方式挂在帖子视图之外，不污染 APP 端信息流共用的 {@link CommPostView}。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommDiscoverFeedItemView {

    /**
     * 帖子摘要（沿用既有装配结果）
     */
    private CommPostView post;

    /**
     * 作者昵称（CIAM 来源；缺失/降级为 {@code null}）
     */
    private String authorName;

    /**
     * 作者头像地址（CIAM 来源；缺失/降级为 {@code null}）
     */
    private String authorAvatarUrl;
}

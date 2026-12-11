package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 社区聚合搜索响应（帖子 + 话题 + 群组三域，各域独立分页）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3.2：正常路径三域恒非空（无结果时 {@code total=0}、{@code items=[]}）；
 * 仅服务不可用降级时整体为 {@code null}。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunitySearchResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 帖子域分页（非空）
     */
    private CommunityPostSearchPageResponse posts;

    /**
     * 话题域分页（非空）
     */
    private CommunityTopicSearchPageResponse topics;

    /**
     * 群组域分页（非空，复用既有分页契约）
     */
    private CommunityGroupPageResponse groups;
}

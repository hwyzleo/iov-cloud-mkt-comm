package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 服务层聚合搜索结果视图（帖子 + 话题 + 群组三域，各域独立分页）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.6：三域恒非空（无结果时 total=0、items=[]）；
 * 帖子域不含个性化字段，viewer 仅用于双向拉黑排除。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommSearchResultView {

    /**
     * 帖子域分页（仅已发布）
     */
    private CommPageView<CommPostView> posts;

    /**
     * 话题域分页（仅正常状态，按帖子数倒序）
     */
    private CommPageView<CommTopicView> topics;

    /**
     * 群组域分页（仅正常状态且非私密）
     */
    private CommPageView<CommGroupView> groups;
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 社区搜索结果视图（US-014：帖子 + 用户）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommSearchView {

    private CommPageView<CommPostView> posts;

    private CommPageView<CommUserRefView> users;
}

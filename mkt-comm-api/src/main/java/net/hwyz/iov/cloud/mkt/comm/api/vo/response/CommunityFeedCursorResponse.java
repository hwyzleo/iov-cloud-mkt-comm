package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 社区信息流游标分页响应（keyset 分页）。
 * <p>
 * MKT-COMM-DSN-CR-003 §4.1：游标分页不再返回 total/page/size；
 * 调用方以 {@code nextCursor} 续翻，{@code hasMore=false} 表示已到末页。
 * 游标不透明且带版本校验，调用方不得解析其内容。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunityFeedCursorResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前批数据
     */
    private List<CommunityFeedItemResponse> items;

    /**
     * 续翻游标（无更多数据时为 null）
     */
    private String nextCursor;

    /**
     * 是否还有更多数据
     */
    private boolean hasMore;
}

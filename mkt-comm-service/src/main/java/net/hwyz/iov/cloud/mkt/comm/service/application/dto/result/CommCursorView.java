package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * keyset 游标分页视图（MKT-COMM-DSN-CR-003 §4.1）。
 * <p>
 * 游标分页不提供 total：实时流的 total 会随时变化且无翻页用途；
 * 调用方以 {@code nextCursor} 续翻，{@code hasMore=false} 表示末页。
 *
 * @param <T> 条目类型
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCursorView<T> {

    private List<T> items;

    private String nextCursor;

    private boolean hasMore;

    /**
     * 空游标视图
     *
     * @return 空视图
     */
    public static <T> CommCursorView<T> empty() {
        return CommCursorView.<T>builder().items(List.of()).nextCursor(null).hasMore(false).build();
    }
}

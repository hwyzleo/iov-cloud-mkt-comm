package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 社区聚合搜索 - 话题域分页响应（物理分页）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3.2：{@code items} 恒为空列表而非 {@code null}。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunityTopicSearchPageResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 总记录数
     */
    private long total;

    /**
     * 页码（从 0 开始）
     */
    private int page;

    /**
     * 页大小
     */
    private int size;

    /**
     * 当前页数据（空列表而非 null）
     */
    private List<CommunitySearchTopicItemResponse> items;

    /**
     * 空分页响应
     *
     * @param page 页码
     * @param size 页大小
     * @return 空分页
     */
    public static CommunityTopicSearchPageResponse empty(int page, int size) {
        return CommunityTopicSearchPageResponse.builder()
                .total(0L)
                .page(page)
                .size(size)
                .items(Collections.emptyList())
                .build();
    }
}

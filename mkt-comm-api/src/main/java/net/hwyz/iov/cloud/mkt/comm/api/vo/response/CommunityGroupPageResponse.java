package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 社区群组分页响应（物理分页）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunityGroupPageResponse implements Serializable {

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
     * 当前页数据
     */
    private List<CommunityGroupItemResponse> items;

    /**
     * 空分页响应
     *
     * @param page 页码
     * @param size 页大小
     * @return 空分页
     */
    public static CommunityGroupPageResponse empty(int page, int size) {
        return CommunityGroupPageResponse.builder()
                .total(0L)
                .page(page)
                .size(size)
                .items(Collections.emptyList())
                .build();
    }
}

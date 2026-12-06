package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 领域分页结果（物理分页）。
 *
 * @param <T> 条目类型
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommPage<T> {

    private List<T> items;

    private long total;

    private int page;

    private int size;

    /**
     * 空分页
     *
     * @param page 页码
     * @param size 页大小
     * @param <T>  条目类型
     * @return 空分页
     */
    public static <T> CommPage<T> empty(int page, int size) {
        return CommPage.<T>builder().items(List.of()).total(0).page(page).size(size).build();
    }
}

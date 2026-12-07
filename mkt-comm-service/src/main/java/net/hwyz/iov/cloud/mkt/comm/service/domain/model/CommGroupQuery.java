package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;

/**
 * 群组检索条件（物理分页下沉）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupQuery {

    private GroupType groupType;

    private GroupStatus status;

    /**
     * 名称/简介关键词
     */
    private String keyword;

    /**
     * 是否包含私密群组（用户端列表/搜索固定 false）
     */
    private boolean includePrivate;

    private int page;

    private int size;
}

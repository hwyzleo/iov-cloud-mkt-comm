package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;

/**
 * 话题检索条件（物理分页下沉）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommTopicQuery {

    private String topicId;

    private String keyword;

    private TopicStatus status;

    private int page;

    private int size;

    /**
     * 是否按帖子数倒序（默认否：置顶优先，运营列表语义）
     * <p>
     * MKT-COMM-DSN-CR-008 §20.4：服务层聚合搜索专属排序（{@code post_count DESC, id DESC}）；
     * 置顶是运营列表语义，不适合搜索结果，故默认 {@code false} 保持既有排序逐字不变。
     */
    private boolean orderByPostCount;
}

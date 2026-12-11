package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 社区聚合搜索 - 话题条目（只读）。
 * <p>
 * MKT-COMM-DSN-CR-008 §20.3.3：服务层搜索结果按 {@code postCount} 倒序，置顶语义属运营列表，不对外暴露。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunitySearchTopicItemResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 话题业务标识
     */
    private String topicId;

    /**
     * 话题名称
     */
    private String name;

    /**
     * 话题下已发布帖子数
     */
    private int postCount;
}

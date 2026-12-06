package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 帖子-话题关联仓储。
 *
 * @author hwyz_leo
 */
public interface CommPostTopicRepository {

    /**
     * 批量查询帖子话题标识
     *
     * @param postIds 帖子标识集合
     * @return 帖子标识 → 话题标识列表
     */
    Map<String, List<String>> findTopicIdsByPostIds(Collection<String> postIds);

    /**
     * 批量写入关联
     *
     * @param postId   帖子标识
     * @param topicIds 话题标识集合
     * @param operator 操作人
     * @param now      服务端时间
     */
    void insertBatch(String postId, Collection<String> topicIds, String operator, Instant now);

    /**
     * 删除帖子全部话题关联
     *
     * @param postId 帖子标识
     */
    void deleteByPostId(String postId);
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 社区话题仓储。
 *
 * @author hwyz_leo
 */
public interface CommTopicRepository {

    /**
     * 按话题标识查询
     *
     * @param topicId 话题标识
     * @return 话题
     */
    Optional<CommTopic> findByTopicId(String topicId);

    /**
     * 按话题名称查询
     *
     * @param name 名称
     * @return 话题
     */
    Optional<CommTopic> findByName(String name);

    /**
     * 批量按名称查询
     *
     * @param names 名称集合
     * @return 话题列表
     */
    List<CommTopic> findByNames(Collection<String> names);

    /**
     * 批量按话题标识查询
     *
     * @param topicIds 话题标识集合
     * @return 话题列表
     */
    List<CommTopic> findByTopicIds(Collection<String> topicIds);

    /**
     * 新增话题
     *
     * @param topic 话题
     */
    void insert(CommTopic topic);

    /**
     * 更新话题（名称/简介/图标/置顶/状态）
     *
     * @param topic 话题
     * @return 影响行数
     */
    int update(CommTopic topic);

    /**
     * 话题帖子数增量回写（已发布 +1 / 删除下架 -1，不小于 0）
     *
     * @param topicId 话题标识
     * @param delta   增量
     * @return 影响行数
     */
    int increasePostCount(String topicId, int delta);

    /**
     * 话题检索（物理分页，置顶优先）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommTopic> search(CommTopicQuery query);
}

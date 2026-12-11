package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommTopicMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommTopicPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 社区话题仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommTopicRepositoryImpl implements CommTopicRepository {

    private final CommTopicMapper topicMapper;

    @Override
    public Optional<CommTopic> findByTopicId(String topicId) {
        return Optional.ofNullable(topicMapper.selectOne(new QueryWrapper<CommTopicPo>()
                        .eq("topic_id", topicId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public Optional<CommTopic> findByName(String name) {
        return Optional.ofNullable(topicMapper.selectOne(new QueryWrapper<CommTopicPo>()
                        .eq("name", name)))
                .map(CommConverter::toDomain);
    }

    @Override
    public List<CommTopic> findByNames(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return List.of();
        }
        return topicMapper.selectList(new QueryWrapper<CommTopicPo>().in("name", names)).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CommTopic> findByTopicIds(Collection<String> topicIds) {
        if (topicIds == null || topicIds.isEmpty()) {
            return List.of();
        }
        return topicMapper.selectList(new QueryWrapper<CommTopicPo>().in("topic_id", topicIds)).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void insert(CommTopic topic) {
        topicMapper.insert(CommConverter.fromDomain(topic));
    }

    @Override
    public int update(CommTopic topic) {
        return topicMapper.updateById(CommConverter.fromDomain(topic));
    }

    @Override
    public int increasePostCount(String topicId, int delta) {
        UpdateWrapper<CommTopicPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("topic_id", topicId)
                .setSql("post_count = GREATEST(post_count + " + delta + ", 0)");
        return topicMapper.update(null, wrapper);
    }

    @Override
    public CommPage<CommTopic> search(CommTopicQuery query) {
        QueryWrapper<CommTopicPo> wrapper = new QueryWrapper<>();
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        if (StringUtils.hasText(query.getTopicId())) {
            wrapper.eq("topic_id", query.getTopicId().trim());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("name", query.getKeyword().trim());
        }
        if (query.isOrderByPostCount()) {
            // MKT-COMM-DSN-CR-008 §20.4：服务层聚合搜索按帖子数倒序，不引入相关度排序；
            // 话题量级小且 keyword LIKE 已过滤候选集，内存排序成本可忽略，无需为 post_count 新增索引
            wrapper.orderByDesc("post_count").orderByDesc("id");
        } else {
            // 运营/用户端话题列表：置顶优先，排序口径不得变更
            wrapper.orderByDesc("is_top").orderByDesc("create_time").orderByDesc("id");
        }
        Page<CommTopicPo> result = topicMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommTopic>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }
}

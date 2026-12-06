package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommPostTopicMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostTopicPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 帖子-话题关联仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommPostTopicRepositoryImpl implements CommPostTopicRepository {

    private final CommPostTopicMapper postTopicMapper;

    @Override
    public Map<String, List<String>> findTopicIdsByPostIds(Collection<String> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Map.of();
        }
        return postTopicMapper.selectList(new QueryWrapper<CommPostTopicPo>()
                        .in("post_id", postIds)).stream()
                .collect(Collectors.groupingBy(CommPostTopicPo::getPostId, LinkedHashMap::new,
                        Collectors.mapping(CommPostTopicPo::getTopicId, Collectors.toList())));
    }

    @Override
    public void insertBatch(String postId, Collection<String> topicIds, String operator, Instant now) {
        if (topicIds == null || topicIds.isEmpty()) {
            return;
        }
        for (String topicId : topicIds) {
            CommPostTopicPo po = new CommPostTopicPo();
            po.setPostId(postId);
            po.setTopicId(topicId);
            po.setCreateBy(operator);
            po.setCreateTime(now);
            po.setModifyBy(operator);
            po.setModifyTime(now);
            postTopicMapper.insert(po);
        }
    }

    @Override
    public void deleteByPostId(String postId) {
        postTopicMapper.delete(new QueryWrapper<CommPostTopicPo>().eq("post_id", postId));
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostImage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommPostImageRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommPostImageMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommPostImagePo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 帖子图片仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommPostImageRepositoryImpl implements CommPostImageRepository {

    private final CommPostImageMapper postImageMapper;

    @Override
    public Map<String, List<CommPostImage>> findByPostIds(Collection<String> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Map.of();
        }
        return postImageMapper.selectList(new QueryWrapper<CommPostImagePo>()
                        .in("post_id", postIds)
                        .orderByAsc("post_id").orderByAsc("sort_no")).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.groupingBy(CommPostImage::getPostId, LinkedHashMap::new,
                        Collectors.toList()));
    }

    @Override
    public void insertBatch(List<CommPostImage> images, String operator, Instant now) {
        if (images == null || images.isEmpty()) {
            return;
        }
        for (CommPostImage image : images) {
            CommPostImagePo po = CommConverter.fromDomain(image);
            po.setCreateBy(operator);
            po.setCreateTime(now);
            po.setModifyBy(operator);
            po.setModifyTime(now);
            postImageMapper.insert(po);
        }
    }

    @Override
    public void deleteByPostId(String postId) {
        postImageMapper.delete(new QueryWrapper<CommPostImagePo>().eq("post_id", postId));
    }
}

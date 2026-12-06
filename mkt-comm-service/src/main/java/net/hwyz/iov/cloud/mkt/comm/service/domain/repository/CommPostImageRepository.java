package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostImage;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 帖子图片仓储。
 *
 * @author hwyz_leo
 */
public interface CommPostImageRepository {

    /**
     * 批量查询帖子图片（按帖子分组，sort 升序）
     *
     * @param postIds 帖子标识集合
     * @return 帖子标识 → 图片列表
     */
    Map<String, List<CommPostImage>> findByPostIds(Collection<String> postIds);

    /**
     * 批量写入帖子图片
     *
     * @param images   图片列表
     * @param operator 操作人
     * @param now      服务端时间
     */
    void insertBatch(List<CommPostImage> images, String operator, Instant now);

    /**
     * 删除帖子全部图片
     *
     * @param postId 帖子标识
     */
    void deleteByPostId(String postId);
}

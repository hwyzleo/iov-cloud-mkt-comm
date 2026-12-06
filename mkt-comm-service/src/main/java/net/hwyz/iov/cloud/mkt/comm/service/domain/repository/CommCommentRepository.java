package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.CommentStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommComment;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommCommentQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * 社区评论仓储。
 *
 * @author hwyz_leo
 */
public interface CommCommentRepository {

    /**
     * 按评论标识查询
     *
     * @param commentId 评论标识
     * @return 评论
     */
    Optional<CommComment> findByCommentId(String commentId);

    /**
     * 新增评论
     *
     * @param comment 评论
     */
    void insert(CommComment comment);

    /**
     * 评论检索（物理分页）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommComment> search(CommCommentQuery query);

    /**
     * 统计某根评论下可见回复数
     *
     * @param rootId 根评论标识
     * @return 数量
     */
    long countReplies(String rootId);

    /**
     * 批量统计根评论回复数
     *
     * @param rootIds 根评论标识集合
     * @return 根评论标识 → 回复数
     */
    Map<String, Long> countRepliesByRootIds(Collection<String> rootIds);

    /**
     * 审核（CAS 状态）
     *
     * @param commentId 评论标识
     * @param from      期望当前状态
     * @param to        目标状态
     * @param operator  操作人
     * @param now       服务端时间
     * @return 影响行数
     */
    int updateStatus(String commentId, CommentStatus from, CommentStatus to, String operator, Instant now);

    /**
     * 下架（CAS 状态，记录下架前状态）
     *
     * @param commentId 评论标识
     * @param expected  期望当前状态
     * @param operator  操作人
     * @param now       服务端时间
     * @return 影响行数
     */
    int offline(String commentId, CommentStatus expected, String operator, Instant now);

    /**
     * 恢复（回到下架前状态）
     *
     * @param commentId 评论标识
     * @param restored  恢复后的状态
     * @param operator  操作人
     * @param now       服务端时间
     * @return 影响行数
     */
    int restore(String commentId, CommentStatus restored, String operator, Instant now);

    /**
     * 点赞数增量回写（不小于 0）
     *
     * @param commentId 评论标识
     * @param delta     增量
     * @return 影响行数
     */
    int increaseLikeCount(String commentId, int delta);
}

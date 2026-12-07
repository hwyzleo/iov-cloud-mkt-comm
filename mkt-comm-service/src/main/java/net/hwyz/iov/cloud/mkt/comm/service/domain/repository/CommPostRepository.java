package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPostQuery;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 社区帖子仓储（接口定义在领域层，实现位于基础设施层）。
 *
 * @author hwyz_leo
 */
public interface CommPostRepository {

    /**
     * 按帖子标识查询（不含图片/话题，由调用方按需批量补齐）
     *
     * @param postId 帖子标识
     * @return 帖子
     */
    Optional<CommPost> findByPostId(String postId);

    /**
     * 批量按帖子标识查询
     *
     * @param postIds 帖子标识集合
     * @return 帖子列表
     */
    List<CommPost> findByPostIds(Collection<String> postIds);

    /**
     * 新增帖子
     *
     * @param post 帖子
     */
    void insert(CommPost post);

    /**
     * 更新正文与转发引用（作者编辑，CAS 状态）
     *
     * @param post             帖子
     * @param expectedStatuses 允许的当前状态
     * @return 影响行数
     */
    int updateContent(CommPost post, Collection<PostStatus> expectedStatuses);

    /**
     * 审核（CAS 状态）
     *
     * @param postId     帖子标识
     * @param from       期望当前状态
     * @param to         目标状态
     * @param reviewUser 审核人
     * @param reviewTime 审核时间
     * @param reason     拒绝原因（通过时为 null）
     * @param operator   操作人
     * @param now        服务端时间
     * @return 影响行数
     */
    int updateReview(String postId, PostStatus from, PostStatus to, String reviewUser, Instant reviewTime,
                     String reason, String operator, Instant now);

    /**
     * 下架（CAS 状态，记录下架前状态）
     *
     * @param postId   帖子标识
     * @param expected 期望当前状态
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int offline(String postId, PostStatus expected, String operator, Instant now);

    /**
     * 恢复（CAS 状态，回到下架前状态）
     *
     * @param postId  帖子标识
     * @param restored 恢复后的状态
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int restore(String postId, PostStatus restored, String operator, Instant now);

    /**
     * 删除（CAS 状态）
     *
     * @param postId           帖子标识
     * @param expectedStatuses 允许的当前状态
     * @param operator         操作人
     * @param now              服务端时间
     * @return 影响行数
     */
    int delete(String postId, Collection<PostStatus> expectedStatuses, String operator, Instant now);

    /**
     * 群内置顶 / 取消置顶（仅群内帖子生效）
     *
     * @param postId   帖子标识
     * @param groupId  群组标识
     * @param pinned   是否置顶
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int updateGroupPinned(String postId, String groupId, boolean pinned, String operator, Instant now);

    /**
     * 帖子检索（物理分页）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommPost> search(CommPostQuery query);

    /**
     * 统计用户帖子数
     *
     * @param userId 用户标识
     * @param status 状态
     * @return 数量
     */
    long countByUser(String userId, PostStatus status);

    /**
     * 统计匹配用户数（US-014：用户搜索结果按 userId 去重）
     *
     * @param keyword 用户标识关键词
     * @return 匹配用户数
     */
    long countMatchedUsers(String keyword);

    /**
     * 用户检索（物理分页，数据库侧去重）
     *
     * @param keyword 用户标识关键词
     * @param page    页码
     * @param size    页大小
     * @return 用户标识分页
     */
    CommPage<String> searchUserIds(String keyword, int page, int size);
}

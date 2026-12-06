package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import java.time.Instant;
import java.util.List;

/**
 * 拉黑仓储（黑名单关系，唯一约束保证幂等）。
 *
 * @author hwyz_leo
 */
public interface CommBlockRepository {

    /**
     * 幂等写入拉黑
     *
     * @param blockId       拉黑标识
     * @param userId        拉黑发起人
     * @param blockedUserId 被拉黑人
     * @param operator      操作人
     * @param now           服务端时间
     * @return true=新建；false=已存在（幂等命中）
     */
    boolean insertIgnore(String blockId, String userId, String blockedUserId, String operator, Instant now);

    /**
     * 解除拉黑
     *
     * @param userId        拉黑发起人
     * @param blockedUserId 被拉黑人
     * @return 影响行数（0 表示原本未拉黑，幂等）
     */
    int delete(String userId, String blockedUserId);

    /**
     * 我拉黑的用户（用于信息流 SQL 过滤）
     *
     * @param userId 用户标识
     * @return 被拉黑用户标识
     */
    List<String> findBlockedUserIds(String userId);

    /**
     * 拉黑我的用户（被拉黑者不可见拉黑者内容，用于信息流 SQL 过滤）
     *
     * @param userId 用户标识
     * @return 拉黑我的用户标识
     */
    List<String> findBlockerUserIds(String userId);

    /**
     * 是否存在任一方向的拉黑关系
     *
     * @param userId  当前用户
     * @param otherId 对方用户
     * @return 是否被阻断
     */
    boolean existsEither(String userId, String otherId);
}

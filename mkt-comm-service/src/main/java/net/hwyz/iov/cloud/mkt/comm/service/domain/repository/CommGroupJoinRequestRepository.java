package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 群组加入申请仓储（唯一约束 group_id + user_id 保证幂等）。
 *
 * @author hwyz_leo
 */
public interface CommGroupJoinRequestRepository {

    /**
     * 按申请标识查询
     *
     * @param requestId 申请标识
     * @return 申请
     */
    Optional<CommGroupJoinRequest> findByRequestId(String requestId);

    /**
     * 按群组 + 用户查询申请
     *
     * @param groupId 群组标识
     * @param userId  用户标识
     * @return 申请
     */
    Optional<CommGroupJoinRequest> findByGroupAndUser(String groupId, String userId);

    /**
     * 批量查询用户在一批群组中的待审核申请（用于列表关系装配）
     *
     * @param userId   用户标识
     * @param groupIds 群组标识集合
     * @return 待审核申请
     */
    List<CommGroupJoinRequest> findPendingByUserAndGroupIds(String userId, Collection<String> groupIds);

    /**
     * 新增申请
     *
     * @param request 申请
     */
    void insert(CommGroupJoinRequest request);

    /**
     * 重新发起申请（已拒绝/已通过记录回到待审核）
     *
     * @param requestId   申请标识
     * @param applyReason 申请理由
     * @param operator    操作人
     * @param now         服务端时间
     * @return 影响行数
     */
    int reopen(String requestId, String applyReason, String operator, Instant now);

    /**
     * 处理申请（CAS 待审核状态）
     *
     * @param requestId 申请标识
     * @param target    目标状态（APPROVED / REJECTED）
     * @param handler   处理人
     * @param now       服务端时间
     * @param operator  操作人
     * @return 影响行数
     */
    int handle(String requestId, GroupJoinRequestStatus target, String handler, Instant now, String operator);
}

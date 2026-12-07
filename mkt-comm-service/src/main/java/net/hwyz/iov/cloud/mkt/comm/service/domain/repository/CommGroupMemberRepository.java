package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 群成员仓储（唯一约束 group_id + user_id 保证幂等）。
 *
 * @author hwyz_leo
 */
public interface CommGroupMemberRepository {

    /**
     * 按群组 + 用户查询成员（含已退出/被移除记录）
     *
     * @param groupId 群组标识
     * @param userId  用户标识
     * @return 成员
     */
    Optional<CommGroupMember> findByGroupAndUser(String groupId, String userId);

    /**
     * 批量查询用户在一批群组中的成员记录（用于列表关系装配，避免 N+1）
     *
     * @param userId   用户标识
     * @param groupIds 群组标识集合
     * @return 成员记录
     */
    List<CommGroupMember> findByUserAndGroupIds(String userId, Collection<String> groupIds);

    /**
     * 新增成员
     *
     * @param member 成员
     */
    void insert(CommGroupMember member);

    /**
     * 重新激活已退出/被移除的成员记录（幂等：唯一约束下不新增行）
     *
     * @param memberId 成员标识
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int activate(String memberId, String operator, Instant now);

    /**
     * 更新成员状态
     *
     * @param groupId  群组标识
     * @param userId   用户标识
     * @param target   目标状态
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int updateStatus(String groupId, String userId, GroupMemberStatus target, String operator, Instant now);

    /**
     * 更新成员角色
     *
     * @param groupId  群组标识
     * @param userId   用户标识
     * @param target   目标角色
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int updateRole(String groupId, String userId, GroupMemberRole target, String operator, Instant now);

    /**
     * 群内禁言（muted_until 到期自动失效）
     *
     * @param groupId     群组标识
     * @param userId      用户标识
     * @param mutedUntil  禁言截止时间（null 表示解除）
     * @param operator    操作人
     * @param now         服务端时间
     * @return 影响行数
     */
    int mute(String groupId, String userId, Instant mutedUntil, String operator, Instant now);

    /**
     * 统计在群成员数
     *
     * @param groupId 群组标识
     * @return 成员数
     */
    long countActive(String groupId);

    /**
     * 成员列表（物理分页，角色优先级：群主 → 管理员 → 成员）
     *
     * @param groupId 群组标识
     * @param status  成员状态
     * @param page    页码
     * @param size    页大小
     * @return 分页结果
     */
    CommPage<CommGroupMember> search(String groupId, GroupMemberStatus status, int page, int size);

    /**
     * 在群成员用户标识（用于群解散通知）
     *
     * @param groupId 群组标识
     * @return 用户标识列表
     */
    List<String> findActiveUserIds(String groupId);

    /**
     * 批量解除全部在群成员关系（群组解散）
     *
     * @param groupId  群组标识
     * @param target   目标状态（QUIT / REMOVED）
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int releaseAll(String groupId, GroupMemberStatus target, String operator, Instant now);

    /**
     * 群主/管理员用户标识（用于加入申请通知）
     *
     * @param groupId 群组标识
     * @return 用户标识列表
     */
    List<String> findManagerUserIds(String groupId);
}

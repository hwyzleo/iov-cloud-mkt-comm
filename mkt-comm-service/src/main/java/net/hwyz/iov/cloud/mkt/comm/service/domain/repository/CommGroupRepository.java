package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

/**
 * 群组仓储（接口定义在领域层，实现位于基础设施层）。
 *
 * @author hwyz_leo
 */
public interface CommGroupRepository {

    /**
     * 按群组标识查询
     *
     * @param groupId 群组标识
     * @return 群组
     */
    Optional<CommGroup> findByGroupId(String groupId);

    /**
     * 新增群组
     *
     * @param group 群组
     */
    void insert(CommGroup group);

    /**
     * 更新群组资料（名称/类型/车系/简介/封面/加入方式/成员上限）
     *
     * @param group    群组
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数（已解散群组不可编辑）
     */
    int updateProfile(CommGroup group, String operator, Instant now);

    /**
     * 群组检索（物理分页）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommGroup> search(CommGroupQuery query);

    /**
     * 状态迁移（CAS 当前状态，已解散群组不再迁移）
     *
     * @param groupId  群组标识
     * @param expected 允许的当前状态
     * @param target   目标状态
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int updateStatus(String groupId, Collection<GroupStatus> expected, GroupStatus target,
                     String operator, Instant now);

    /**
     * 转让群主
     *
     * @param groupId  群组标识
     * @param ownerId  新群主
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int updateOwner(String groupId, String ownerId, String operator, Instant now);

    /**
     * 原子占用一个成员名额（member_count &lt; member_limit 才成功，防并发超员）
     *
     * @param groupId  群组标识
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数（0 表示已满/群组不可加入）
     */
    int reserveMemberSlot(String groupId, String operator, Instant now);

    /**
     * 释放成员名额（GREATEST 兜底不为负）
     *
     * @param groupId  群组标识
     * @param delta    释放数量（正数）
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int releaseMemberSlot(String groupId, int delta, String operator, Instant now);
}

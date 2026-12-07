package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;

import java.time.Clock;
import java.time.Instant;

/**
 * 群组访问策略（成员/角色/群状态前置校验）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.4：入群前校验成员上限与封禁状态；
 * 群内发帖/评论要求「正常群 + 在群成员 + 未被群禁言」；群管理要求群主/管理员。
 *
 * @author hwyz_leo
 */
public class CommGroupPolicy {

    private final CommGroupRepository groupRepository;

    private final CommGroupMemberRepository memberRepository;

    private final Clock clock;

    public CommGroupPolicy(CommGroupRepository groupRepository, CommGroupMemberRepository memberRepository,
                           Clock clock) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.clock = clock;
    }

    /**
     * 查询群组（不存在或已解散 404）
     *
     * @param groupId 群组标识
     * @return 群组
     */
    public CommGroup requireViewable(String groupId) {
        CommGroup group = groupRepository.findByGroupId(groupId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_GROUP_NOT_FOUND,
                        "群组不存在: " + groupId));
        if (group.disbanded()) {
            throw new CommException(CommErrorCode.COMM_GROUP_NOT_FOUND, "群组已解散: " + groupId);
        }
        return group;
    }

    /**
     * 查询群组（用于写操作；不存在 404，已解散 409）
     *
     * @param groupId 群组标识
     * @return 群组
     */
    public CommGroup requireActive(String groupId) {
        CommGroup group = groupRepository.findByGroupId(groupId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_GROUP_NOT_FOUND,
                        "群组不存在: " + groupId));
        requireNotDisbanded(group);
        return group;
    }

    /**
     * 校验群组可新增内容（封禁 403 / 解散 409）
     *
     * @param group 群组
     */
    public void requireWritable(CommGroup group) {
        if (group.disbanded()) {
            throw new CommException(CommErrorCode.COMM_GROUP_ALREADY_DISBANDED,
                    "群组已解散: " + group.getGroupId());
        }
        if (group.banned()) {
            throw new CommException(CommErrorCode.COMM_GROUP_BANNED,
                    "群组已封禁: " + group.getGroupId());
        }
    }

    /**
     * 要求当前用户为在群成员
     *
     * @param groupId 群组标识
     * @param userId  用户标识
     * @return 成员记录
     */
    public CommGroupMember requireMember(String groupId, String userId) {
        return memberRepository.findByGroupAndUser(groupId, userId)
                .filter(CommGroupMember::active)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_GROUP_NOT_MEMBER,
                        "非群成员: groupId=" + groupId + ", userId=" + userId));
    }

    /**
     * 要求当前用户为群主/管理员
     *
     * @param groupId 群组标识
     * @param userId  用户标识
     * @return 成员记录
     */
    public CommGroupMember requireManager(String groupId, String userId) {
        CommGroupMember member = requireMember(groupId, userId);
        if (!member.manager()) {
            throw new CommException(CommErrorCode.COMM_GROUP_PERMISSION_DENIED,
                    "非群主或管理员: userId=" + userId);
        }
        return member;
    }

    /**
     * 要求当前用户为群主
     *
     * @param groupId 群组标识
     * @param userId  用户标识
     * @return 成员记录
     */
    public CommGroupMember requireOwner(String groupId, String userId) {
        CommGroupMember member = requireMember(groupId, userId);
        if (member.getRole() != GroupMemberRole.OWNER) {
            throw new CommException(CommErrorCode.COMM_GROUP_PERMISSION_DENIED,
                    "仅群主可执行该操作: userId=" + userId);
        }
        return member;
    }

    /**
     * 群内发帖/评论前置校验：正常群 + 在群成员 + 未被群禁言
     *
     * @param groupId 群组标识
     * @param userId  用户标识
     */
    public void requireCanPublishInGroup(String groupId, String userId) {
        CommGroup group = requireActive(groupId);
        requireWritable(group);
        CommGroupMember member = requireMember(groupId, userId);
        if (member.muted(Instant.now(clock))) {
            throw new CommException(CommErrorCode.COMM_GROUP_MEMBER_MUTED,
                    "你在本群处于禁言状态: groupId=" + groupId);
        }
    }

    /**
     * 校验群组未解散
     *
     * @param group 群组
     */
    public void requireNotDisbanded(CommGroup group) {
        if (group.getStatus() == GroupStatus.DISBANDED) {
            throw new CommException(CommErrorCode.COMM_GROUP_ALREADY_DISBANDED,
                    "群组已解散: " + group.getGroupId());
        }
    }
}

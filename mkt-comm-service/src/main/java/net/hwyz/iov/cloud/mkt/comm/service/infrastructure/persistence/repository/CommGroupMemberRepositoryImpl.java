package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberRole;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupMemberStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupMember;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommGroupMemberMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommGroupMemberPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 群成员仓储实现（列表查询全部走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommGroupMemberRepositoryImpl implements CommGroupMemberRepository {

    private static final String ROLE_ORDER = "ORDER BY FIELD(role, 'OWNER', 'ADMIN', 'MEMBER'), joined_at ASC, id ASC";

    private final CommGroupMemberMapper memberMapper;

    @Override
    public Optional<CommGroupMember> findByGroupAndUser(String groupId, String userId) {
        return Optional.ofNullable(memberMapper.selectOne(new QueryWrapper<CommGroupMemberPo>()
                        .eq("group_id", groupId)
                        .eq("user_id", userId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public List<CommGroupMember> findByUserAndGroupIds(String userId, Collection<String> groupIds) {
        if (groupIds == null || groupIds.isEmpty()) {
            return List.of();
        }
        return memberMapper.selectList(new QueryWrapper<CommGroupMemberPo>()
                        .eq("user_id", userId)
                        .in("group_id", groupIds)).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void insert(CommGroupMember member) {
        memberMapper.insert(CommConverter.fromDomain(member));
    }

    @Override
    public int activate(String memberId, String operator, Instant now) {
        UpdateWrapper<CommGroupMemberPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("member_id", memberId)
                .in("status", List.of(GroupMemberStatus.QUIT.name(), GroupMemberStatus.REMOVED.name()))
                .set("status", GroupMemberStatus.NORMAL.name())
                .set("role", GroupMemberRole.MEMBER.name())
                .set("muted_until", null)
                .set("joined_at", now)
                .set("modify_by", operator)
                .set("modify_time", now);
        return memberMapper.update(null, wrapper);
    }

    @Override
    public int updateStatus(String groupId, String userId, GroupMemberStatus target, String operator, Instant now) {
        UpdateWrapper<CommGroupMemberPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .eq("user_id", userId)
                .eq("status", GroupMemberStatus.NORMAL.name())
                .set("status", target.name())
                .set("muted_until", null)
                .set("modify_by", operator)
                .set("modify_time", now);
        return memberMapper.update(null, wrapper);
    }

    @Override
    public int updateRole(String groupId, String userId, GroupMemberRole target, String operator, Instant now) {
        UpdateWrapper<CommGroupMemberPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .eq("user_id", userId)
                .eq("status", GroupMemberStatus.NORMAL.name())
                .set("role", target.name())
                .set("modify_by", operator)
                .set("modify_time", now);
        return memberMapper.update(null, wrapper);
    }

    @Override
    public int mute(String groupId, String userId, Instant mutedUntil, String operator, Instant now) {
        UpdateWrapper<CommGroupMemberPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .eq("user_id", userId)
                .eq("status", GroupMemberStatus.NORMAL.name())
                .set("muted_until", mutedUntil)
                .set("modify_by", operator)
                .set("modify_time", now);
        return memberMapper.update(null, wrapper);
    }

    @Override
    public long countActive(String groupId) {
        return memberMapper.selectCount(new QueryWrapper<CommGroupMemberPo>()
                .eq("group_id", groupId)
                .eq("status", GroupMemberStatus.NORMAL.name()));
    }

    @Override
    public CommPage<CommGroupMember> search(String groupId, GroupMemberStatus status, int page, int size) {
        QueryWrapper<CommGroupMemberPo> wrapper = new QueryWrapper<>();
        wrapper.eq("group_id", groupId);
        if (status != null) {
            wrapper.eq("status", status.name());
        }
        wrapper.last(ROLE_ORDER);
        Page<CommGroupMemberPo> result = memberMapper.selectPage(
                new Page<>(page + 1L, size), wrapper);
        return CommPage.<CommGroupMember>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(page)
                .size(size)
                .build();
    }

    @Override
    public List<String> findActiveUserIds(String groupId) {        return memberMapper.selectList(new QueryWrapper<CommGroupMemberPo>()
                        .select("user_id")
                        .eq("group_id", groupId)
                        .eq("status", GroupMemberStatus.NORMAL.name())).stream()
                .map(CommGroupMemberPo::getUserId)
                .collect(Collectors.toList());
    }

    @Override
    public int releaseAll(String groupId, GroupMemberStatus target, String operator, Instant now) {
        UpdateWrapper<CommGroupMemberPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .eq("status", GroupMemberStatus.NORMAL.name())
                .set("status", target.name())
                .set("muted_until", null)
                .set("modify_by", operator)
                .set("modify_time", now);
        return memberMapper.update(null, wrapper);
    }

    @Override
    public List<String> findManagerUserIds(String groupId) {
        return memberMapper.selectList(new QueryWrapper<CommGroupMemberPo>()
                        .select("user_id")
                        .eq("group_id", groupId)
                        .eq("status", GroupMemberStatus.NORMAL.name())
                        .in("role", List.of(GroupMemberRole.OWNER.name(), GroupMemberRole.ADMIN.name()))).stream()
                .map(CommGroupMemberPo::getUserId)
                .collect(Collectors.toList());
    }
}

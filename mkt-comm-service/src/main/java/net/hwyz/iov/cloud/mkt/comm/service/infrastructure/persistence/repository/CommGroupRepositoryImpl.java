package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroup;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommGroupMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommGroupPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 群组仓储实现（列表查询全部走 SQL 物理分页）。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommGroupRepositoryImpl implements CommGroupRepository {

    private final CommGroupMapper groupMapper;

    @Override
    public Optional<CommGroup> findByGroupId(String groupId) {
        return Optional.ofNullable(groupMapper.selectOne(new QueryWrapper<CommGroupPo>()
                        .eq("group_id", groupId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public void insert(CommGroup group) {
        groupMapper.insert(CommConverter.fromDomain(group));
    }

    @Override
    public int updateProfile(CommGroup group, String operator, Instant now) {
        UpdateWrapper<CommGroupPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", group.getGroupId())
                .ne("status", GroupStatus.DISBANDED.name())
                .set("name", group.getName())
                .set("group_type", group.getGroupType() == null ? null : group.getGroupType().name())
                .set("vehicle_series_id", group.getVehicleSeriesId())
                .set("description", group.getDescription())
                .set("avatar", group.getAvatar())
                .set("join_mode", group.getJoinMode() == null ? null : group.getJoinMode().name())
                .set("member_limit", group.getMemberLimit())
                .set("modify_by", operator)
                .set("modify_time", now);
        return groupMapper.update(null, wrapper);
    }

    @Override
    public CommPage<CommGroup> search(CommGroupQuery query) {
        QueryWrapper<CommGroupPo> wrapper = new QueryWrapper<>();
        if (query.getGroupType() != null) {
            wrapper.eq("group_type", query.getGroupType().name());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(nested -> nested.like("name", keyword).or().like("description", keyword));
        }
        if (!query.isIncludePrivate()) {
            wrapper.ne("join_mode", GroupJoinMode.PRIVATE.name());
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<CommGroupPo> result = groupMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommGroup>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public int updateStatus(String groupId, Collection<GroupStatus> expected, GroupStatus target,
                            String operator, Instant now) {
        UpdateWrapper<CommGroupPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .ne("status", GroupStatus.DISBANDED.name())
                .in("status", expected.stream().map(Enum::name).collect(Collectors.toList()))
                .set("status", target.name())
                .set("modify_by", operator)
                .set("modify_time", now);
        return groupMapper.update(null, wrapper);
    }

    @Override
    public int updateOwner(String groupId, String ownerId, String operator, Instant now) {
        UpdateWrapper<CommGroupPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .set("owner_id", ownerId)
                .set("modify_by", operator)
                .set("modify_time", now);
        return groupMapper.update(null, wrapper);
    }

    @Override
    public int reserveMemberSlot(String groupId, String operator, Instant now) {
        UpdateWrapper<CommGroupPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .eq("status", GroupStatus.NORMAL.name())
                .apply("member_count < member_limit")
                .setSql("member_count = member_count + 1")
                .set("modify_by", operator)
                .set("modify_time", now);
        return groupMapper.update(null, wrapper);
    }

    @Override
    public int releaseMemberSlot(String groupId, int delta, String operator, Instant now) {
        if (delta <= 0) {
            return 0;
        }
        UpdateWrapper<CommGroupPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("group_id", groupId)
                .setSql("member_count = GREATEST(member_count - " + delta + ", 0)")
                .set("modify_by", operator)
                .set("modify_time", now);
        return groupMapper.update(null, wrapper);
    }
}

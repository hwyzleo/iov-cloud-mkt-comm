package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinRequestStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommGroupJoinRequest;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupJoinRequestRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommGroupJoinRequestMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommGroupJoinRequestPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 群组加入申请仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommGroupJoinRequestRepositoryImpl implements CommGroupJoinRequestRepository {

    private final CommGroupJoinRequestMapper joinRequestMapper;

    @Override
    public Optional<CommGroupJoinRequest> findByRequestId(String requestId) {
        return Optional.ofNullable(joinRequestMapper.selectOne(new QueryWrapper<CommGroupJoinRequestPo>()
                        .eq("request_id", requestId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public Optional<CommGroupJoinRequest> findByGroupAndUser(String groupId, String userId) {
        return Optional.ofNullable(joinRequestMapper.selectOne(new QueryWrapper<CommGroupJoinRequestPo>()
                        .eq("group_id", groupId)
                        .eq("user_id", userId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public List<CommGroupJoinRequest> findPendingByUserAndGroupIds(String userId, Collection<String> groupIds) {
        if (groupIds == null || groupIds.isEmpty()) {
            return List.of();
        }
        return joinRequestMapper.selectList(new QueryWrapper<CommGroupJoinRequestPo>()
                        .eq("user_id", userId)
                        .eq("status", GroupJoinRequestStatus.PENDING.name())
                        .in("group_id", groupIds)).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void insert(CommGroupJoinRequest request) {
        joinRequestMapper.insert(CommConverter.fromDomain(request));
    }

    @Override
    public int reopen(String requestId, String applyReason, String operator, Instant now) {
        UpdateWrapper<CommGroupJoinRequestPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("request_id", requestId)
                .in("status", List.of(GroupJoinRequestStatus.APPROVED.name(),
                        GroupJoinRequestStatus.REJECTED.name()))
                .set("status", GroupJoinRequestStatus.PENDING.name())
                .set("apply_reason", StringUtils.hasText(applyReason) ? applyReason : null)
                .set("handler", null)
                .set("handle_time", null)
                .set("modify_by", operator)
                .set("modify_time", now);
        return joinRequestMapper.update(null, wrapper);
    }

    @Override
    public int handle(String requestId, GroupJoinRequestStatus target, String handler, Instant now,
                      String operator) {
        UpdateWrapper<CommGroupJoinRequestPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("request_id", requestId)
                .eq("status", GroupJoinRequestStatus.PENDING.name())
                .set("status", target.name())
                .set("handler", handler)
                .set("handle_time", now)
                .set("modify_by", operator)
                .set("modify_time", now);
        return joinRequestMapper.update(null, wrapper);
    }
}

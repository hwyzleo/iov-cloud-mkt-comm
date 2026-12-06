package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommBanQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserBanRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommUserBanMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommUserBanPo;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户禁言 / 封禁仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommUserBanRepositoryImpl implements CommUserBanRepository {

    private final CommUserBanMapper userBanMapper;

    @Override
    public void insert(CommUserBan ban) {
        userBanMapper.insert(CommConverter.fromDomain(ban));
    }

    @Override
    public Optional<CommUserBan> findActive(String userId, Instant now) {
        List<CommUserBanPo> list = userBanMapper.selectList(new QueryWrapper<CommUserBanPo>()
                .eq("user_id", userId)
                .eq("status", BanStatus.ACTIVE.name())
                .le("start_time", now)
                .and(wrapper -> wrapper.isNull("end_time").or().gt("end_time", now))
                .orderByDesc("start_time").orderByDesc("id")
                .last("LIMIT 1"));
        return list.stream().findFirst().map(CommConverter::toDomain);
    }

    @Override
    public int release(String userId, String operator, Instant now) {
        UpdateWrapper<CommUserBanPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("user_id", userId)
                .eq("status", BanStatus.ACTIVE.name())
                .set("status", BanStatus.RELEASED.name())
                .set("modify_by", operator)
                .set("modify_time", now);
        return userBanMapper.update(null, wrapper);
    }

    @Override
    public CommPage<CommUserBan> search(CommBanQuery query) {
        QueryWrapper<CommUserBanPo> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getUserId())) {
            wrapper.eq("user_id", query.getUserId().trim());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<CommUserBanPo> result = userBanMapper.selectPage(new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommUserBan>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }
}

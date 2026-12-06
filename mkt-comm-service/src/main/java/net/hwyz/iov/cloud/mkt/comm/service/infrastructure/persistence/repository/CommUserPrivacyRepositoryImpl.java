package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserPrivacyRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommUserPrivacyMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommUserPrivacyPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 用户隐私设置仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommUserPrivacyRepositoryImpl implements CommUserPrivacyRepository {

    private final CommUserPrivacyMapper userPrivacyMapper;

    @Override
    public Optional<CommUserPrivacy> findByUserId(String userId) {
        return Optional.ofNullable(userPrivacyMapper.selectOne(new QueryWrapper<CommUserPrivacyPo>()
                        .eq("user_id", userId)))
                .map(CommConverter::toDomain);
    }

    @Override
    public void upsert(CommUserPrivacy privacy) {
        UpdateWrapper<CommUserPrivacyPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("user_id", privacy.getUserId())
                .set("profile_visibility", privacy.getProfileVisibility().name())
                .set("favorite_visibility", privacy.getFavoriteVisibility().name())
                .set("modify_by", privacy.getModifyBy())
                .set("modify_time", privacy.getModifyTime());
        if (userPrivacyMapper.update(null, wrapper) > 0) {
            return;
        }
        try {
            userPrivacyMapper.insert(CommConverter.fromDomain(privacy));
        } catch (DuplicateKeyException exception) {
            userPrivacyMapper.update(null, wrapper);
        }
    }
}

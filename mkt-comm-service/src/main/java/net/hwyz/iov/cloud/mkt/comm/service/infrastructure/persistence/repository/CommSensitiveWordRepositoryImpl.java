package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWordQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommSensitiveWordRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.converter.CommConverter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.mapper.CommSensitiveWordMapper;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.persistence.po.CommSensitiveWordPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 敏感词仓储实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class CommSensitiveWordRepositoryImpl implements CommSensitiveWordRepository {

    private final CommSensitiveWordMapper sensitiveWordMapper;

    @Override
    public Optional<CommSensitiveWord> findByWord(String word) {
        return Optional.ofNullable(sensitiveWordMapper.selectOne(new QueryWrapper<CommSensitiveWordPo>()
                        .eq("word", word)))
                .map(CommConverter::toDomain);
    }

    @Override
    public boolean insertIgnore(CommSensitiveWord word) {
        try {
            sensitiveWordMapper.insert(CommConverter.fromDomain(word));
            return true;
        } catch (DuplicateKeyException exception) {
            return false;
        }
    }

    @Override
    public int update(CommSensitiveWord word) {
        UpdateWrapper<CommSensitiveWordPo> wrapper = new UpdateWrapper<>();
        wrapper.eq("word", word.getWord())
                .set("category", word.getCategory())
                .set("level", word.getLevel() == null ? null : word.getLevel().name())
                .set("status", word.getStatus() == null ? null : word.getStatus().name())
                .set("modify_by", word.getModifyBy())
                .set("modify_time", word.getModifyTime());
        return sensitiveWordMapper.update(null, wrapper);
    }

    @Override
    public int delete(String word) {
        return sensitiveWordMapper.delete(new QueryWrapper<CommSensitiveWordPo>().eq("word", word));
    }

    @Override
    public CommPage<CommSensitiveWord> search(CommSensitiveWordQuery query) {
        QueryWrapper<CommSensitiveWordPo> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like("word", query.getKeyword().trim());
        }
        if (query.getLevel() != null) {
            wrapper.eq("level", query.getLevel().name());
        }
        if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus().name());
        }
        wrapper.orderByDesc("create_time").orderByDesc("id");
        Page<CommSensitiveWordPo> result = sensitiveWordMapper.selectPage(
                new Page<>(query.getPage() + 1L, query.getSize()), wrapper);
        return CommPage.<CommSensitiveWord>builder()
                .items(result.getRecords().stream().map(CommConverter::toDomain).collect(Collectors.toList()))
                .total(result.getTotal())
                .page(query.getPage())
                .size(query.getSize())
                .build();
    }

    @Override
    public List<CommSensitiveWord> findEnabled() {
        return sensitiveWordMapper.selectList(new QueryWrapper<CommSensitiveWordPo>()
                        .eq("status", EnabledStatus.ENABLED.name())).stream()
                .map(CommConverter::toDomain)
                .collect(Collectors.toList());
    }
}

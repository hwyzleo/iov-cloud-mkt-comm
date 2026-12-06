package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserPrivacy;

import java.util.Optional;

/**
 * 用户隐私设置仓储。
 *
 * @author hwyz_leo
 */
public interface CommUserPrivacyRepository {

    /**
     * 查询隐私设置
     *
     * @param userId 用户标识
     * @return 隐私设置
     */
    Optional<CommUserPrivacy> findByUserId(String userId);

    /**
     * 写入或更新隐私设置（user_id 唯一）
     *
     * @param privacy 隐私设置
     */
    void upsert(CommUserPrivacy privacy);
}

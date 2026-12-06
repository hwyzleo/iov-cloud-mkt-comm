package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommBanQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;

import java.time.Instant;
import java.util.Optional;

/**
 * 用户禁言 / 封禁仓储。
 *
 * @author hwyz_leo
 */
public interface CommUserBanRepository {

    /**
     * 新增处置
     *
     * @param ban 处置
     */
    void insert(CommUserBan ban);

    /**
     * 查询当前生效处置（到期自动失效按 end_time 判定）
     *
     * @param userId 用户标识
     * @param now    服务端时间
     * @return 生效处置
     */
    Optional<CommUserBan> findActive(String userId, Instant now);

    /**
     * 解除处置（CAS：ACTIVE → RELEASED）
     *
     * @param userId   用户标识
     * @param operator 操作人
     * @param now      服务端时间
     * @return 影响行数
     */
    int release(String userId, String operator, Instant now);

    /**
     * 处置检索（物理分页）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommUserBan> search(CommBanQuery query);
}

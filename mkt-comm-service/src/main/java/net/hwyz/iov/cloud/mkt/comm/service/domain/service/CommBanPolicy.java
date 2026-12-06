package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BanType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserBan;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserBanRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * 用户处置策略（US-023）。
 * <p>
 * 禁言（MUTE）禁止发帖/评论；封禁（BAN）禁止社区全功能（关注/收藏/点赞/互动）；
 * 到期按 end_time 自动失效，无需定时任务。
 *
 * @author hwyz_leo
 */
public class CommBanPolicy {

    private final CommUserBanRepository userBanRepository;

    private final Clock clock;

    public CommBanPolicy(CommUserBanRepository userBanRepository, Clock clock) {
        this.userBanRepository = userBanRepository;
        this.clock = clock;
    }

    /**
     * 写内容（发帖/评论）前置校验：禁言或封禁均拒绝
     *
     * @param userId 用户标识
     */
    public void requireCanPublish(String userId) {
        Optional<CommUserBan> ban = activeBan(userId);
        ban.ifPresent(value -> {
            throw new CommException(CommErrorCode.COMM_USER_BANNED,
                    value.getBanType() == BanType.MUTE ? "账号处于禁言状态" : "账号处于封禁状态");
        });
    }

    /**
     * 互动（点赞/关注/收藏/举报）前置校验：仅封禁拒绝
     *
     * @param userId 用户标识
     */
    public void requireCanInteract(String userId) {
        Optional<CommUserBan> ban = activeBan(userId);
        ban.filter(value -> value.getBanType() == BanType.BAN)
                .ifPresent(value -> {
                    throw new CommException(CommErrorCode.COMM_USER_BANNED, "账号处于封禁状态");
                });
    }

    /**
     * 当前是否封禁中（全功能）
     *
     * @param userId 用户标识
     * @return 是否封禁
     */
    public boolean banned(String userId) {
        return activeBan(userId).filter(value -> value.getBanType() == BanType.BAN).isPresent();
    }

    private Optional<CommUserBan> activeBan(String userId) {
        if (userId == null || userId.isEmpty()) {
            return Optional.empty();
        }
        return userBanRepository.findActive(userId, Instant.now(clock));
    }
}

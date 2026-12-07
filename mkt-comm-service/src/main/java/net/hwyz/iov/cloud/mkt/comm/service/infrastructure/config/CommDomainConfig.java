package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config;

import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupMemberRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommGroupRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommNotificationRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommSensitiveWordRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommUserBanRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommBanPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommGroupPolicy;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommNotificationDispatcher;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * 社区域层对象装配。
 * <p>
 * 域层不依赖 Spring：敏感词过滤、处置策略与通知派发由本配置显式装配为 Bean；
 * 统一注入 UTC Clock，便于集成测试使用可控时钟验证时间字段。
 *
 * @author hwyz_leo
 */
@Configuration
public class CommDomainConfig {

    /**
     * 敏感词过滤器（词库快照缓存，运营变更后刷新）
     *
     * @param sensitiveWordRepository 敏感词仓储
     * @return 过滤器
     */
    @Bean
    public CommSensitiveWordFilter commSensitiveWordFilter(CommSensitiveWordRepository sensitiveWordRepository) {
        return new CommSensitiveWordFilter(sensitiveWordRepository);
    }

    /**
     * 用户处置策略
     *
     * @param userBanRepository 处置仓储
     * @param commClock         UTC 时钟
     * @return 策略
     */
    @Bean
    public CommBanPolicy commBanPolicy(CommUserBanRepository userBanRepository, Clock commClock) {
        return new CommBanPolicy(userBanRepository, commClock);
    }

    /**
     * 站内通知派发
     *
     * @param notificationRepository 通知仓储
     * @param commClock              UTC 时钟
     * @return 派发器
     */
    @Bean
    public CommNotificationDispatcher commNotificationDispatcher(
            CommNotificationRepository notificationRepository, Clock commClock) {
        return new CommNotificationDispatcher(notificationRepository, commClock);
    }

    /**
     * 业务时钟（全 UTC；集成测试可替换为固定时钟）
     *
     * @return UTC 时钟
     */
    @Bean
    public Clock commClock() {
        return Clock.systemUTC();
    }

    /**
     * 群组访问策略（成员/角色/群状态前置校验）
     *
     * @param groupRepository  群组仓储
     * @param memberRepository 群成员仓储
     * @param commClock        UTC 时钟
     * @return 策略
     */
    @Bean
    public CommGroupPolicy commGroupPolicy(CommGroupRepository groupRepository,
                                           CommGroupMemberRepository memberRepository,
                                           Clock commClock) {
        return new CommGroupPolicy(groupRepository, memberRepository, commClock);
    }
}

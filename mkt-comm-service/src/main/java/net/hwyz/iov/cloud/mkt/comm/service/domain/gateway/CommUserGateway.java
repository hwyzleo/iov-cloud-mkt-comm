package net.hwyz.iov.cloud.mkt.comm.service.domain.gateway;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommUserRef;

import java.util.Collection;
import java.util.Map;

/**
 * 用户展示信息只读网关（SEC-CIAM）。
 * <p>
 * MKT-COMM-DSN-CR-004 §2 / §5：探索页 {@code /feed} 的作者昵称/头像从 CIAM 只读引用，
 * 单页对去重后的 {@code userId} 只发起<b>一次</b>批量调用，禁止 N+1。
 * <p>
 * 与 {@link CommVehicleSeriesGateway}（不可用即拒绝 104017）语义刻意区分：
 * 作者信息是展示增强，正文是主体，任何失败都不得中断浏览。
 *
 * @author hwyz_leo
 */
public interface CommUserGateway {

    /**
     * 批量查询用户展示信息
     * <p>
     * 契约：实现不得抛异常、不得返回 {@code null}；CIAM 降级/超时/异常/未命中一律返回空 {@code Map}
     * （或仅含命中项的 {@code Map}），由调用方将缺失作者字段置 {@code null}。
     *
     * @param userIds 待查询用户标识集合（实现侧去重、忽略空白元素）
     * @return {@code userId → 展示信息}，无命中或不可用时为空 {@code Map}
     */
    Map<String, CommUserRef> findByUserIds(Collection<String> userIds);
}

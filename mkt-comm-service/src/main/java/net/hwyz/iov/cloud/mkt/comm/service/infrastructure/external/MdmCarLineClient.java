package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.framework.common.constant.ServiceNameConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * EDD-MDM 车系主数据只读客户端（群组子域内部使用）。
 * <p>
 * 说明：不复用 edd-mdm-api 的 {@code CarLineService}，因为其 FallbackFactory 把
 * 「车系不存在」与「主数据服务不可用」都折叠为 null，调用方无法区分 404 与 503
 * （MKT-COMM-DSN-CR-002 修订补充 1：不可用时必须拒绝并返回 104017，不返回部分数据）。
 * 这里直连同一服务契约路径，保留原始 HTTP 语义，业务 DTO 仍复用 {@link CarLineResponse}。
 *
 * @author hwyz_leo
 */
@FeignClient(name = ServiceNameConstants.EDD_MDM, contextId = "commMdmCarLineClient",
        path = "/api/service/carLine/v1")
public interface MdmCarLineClient {

    /**
     * 按车系 code 查询车系主数据
     *
     * @param code 车系 code
     * @return 车系
     */
    @GetMapping("/{code}")
    CarLineResponse getByCode(@PathVariable("code") String code);
}

package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.external;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.mdm.api.vo.response.CarLineResponse;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.gateway.CommVehicleSeriesGateway;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommVehicleSeries;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * 车系主数据网关实现（EDD-MDM Feign 只读）。
 * <p>
 * MKT-COMM-DSN-CR-002 修订补充 1：主数据不可用时拒绝而非返回部分数据（104017）；
 * 车系确实不存在时返回空，由应用层按参数错误拒绝建群。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MdmVehicleSeriesGatewayImpl implements CommVehicleSeriesGateway {

    private static final String NOT_FOUND_MARK = "车系不存在";

    private final MdmCarLineClient carLineClient;

    @Override
    public Optional<CommVehicleSeries> findSeries(String seriesId) {
        if (!StringUtils.hasText(seriesId)) {
            return Optional.empty();
        }
        String code = seriesId.trim();
        try {
            CarLineResponse response = carLineClient.getByCode(code);
            if (response == null || !StringUtils.hasText(response.getCode())) {
                return Optional.empty();
            }
            String name = StringUtils.hasText(response.getNameLocal())
                    ? response.getNameLocal() : response.getName();
            return Optional.of(CommVehicleSeries.builder()
                    .seriesId(response.getCode())
                    .name(name)
                    .build());
        } catch (FeignException.NotFound exception) {
            return Optional.empty();
        } catch (FeignException exception) {
            // EDD-MDM 对不存在的数据返回运行时异常（HTTP 500），按响应体区分「不存在」与「不可用」
            if (exception.contentUTF8() != null && exception.contentUTF8().contains(NOT_FOUND_MARK)) {
                return Optional.empty();
            }
            log.error("车系主数据服务不可用: seriesId={}, status={}, cause={}",
                    code, exception.status(), exception.getMessage());
            throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                    "车系主数据服务暂不可用，请稍后重试");
        } catch (RuntimeException exception) {
            log.error("车系主数据服务调用失败: seriesId={}, cause={}", code, exception.getMessage());
            throw new CommException(CommErrorCode.COMM_TEMPORARILY_UNAVAILABLE,
                    "车系主数据服务暂不可用，请稍后重试");
        }
    }
}

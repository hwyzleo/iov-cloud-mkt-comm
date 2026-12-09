package net.hwyz.iov.cloud.mkt.comm.service.application.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.domain.interaction.ReportTargetHandler;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 举报目标处理器注册表（取代举报链路的 if/else 二元分支）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.4：举报目标只允许 {@code POST} / {@code COMMENT}；
 * {@code ACTIVITY} 等不接受的目标类型统一返回 {@code 104011}（活动本体归 CMS，comm 无权处置）。
 *
 * @author hwyz_leo
 */
@Component
public class ReportTargetHandlerRegistry {

    private final Map<TargetType, ReportTargetHandler> handlers = new EnumMap<>(TargetType.class);

    public ReportTargetHandlerRegistry(List<ReportTargetHandler> handlers) {
        handlers.forEach(handler -> this.handlers.put(handler.targetType(), handler));
        if (!this.handlers.containsKey(TargetType.POST)
                || !this.handlers.containsKey(TargetType.COMMENT)) {
            throw new IllegalStateException("举报目标处理器缺失: 必须实现 POST 与 COMMENT");
        }
    }

    /**
     * 是否支持该举报目标类型
     *
     * @param targetType 目标类型
     * @return 是否支持
     */
    public boolean supports(TargetType targetType) {
        return targetType != null && handlers.containsKey(targetType);
    }

    /**
     * 取处理器（不支持的类型抛参数错误）
     *
     * @param targetType 目标类型
     * @return 处理器
     */
    public ReportTargetHandler require(TargetType targetType) {
        if (!supports(targetType)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "举报目标类型不支持: " + targetType);
        }
        return handlers.get(targetType);
    }
}

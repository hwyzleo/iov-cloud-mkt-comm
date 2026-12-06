package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 点赞 / 取消点赞请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommLikeRequest {

    @NotBlank(message = "目标类型不能为空")
    private String targetType;

    @NotBlank(message = "目标标识不能为空")
    private String targetId;
}

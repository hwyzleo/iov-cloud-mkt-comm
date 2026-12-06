package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 关注 / 取关 / 拉黑请求。
 *
 * @author hwyz_leo
 */
@Data
public class CommFollowRequest {

    @NotBlank(message = "目标用户不能为空")
    private String targetUserId;
}

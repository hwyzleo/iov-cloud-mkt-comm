package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 运营建群请求（MKT-COMM-DSN-CR-002 US-027）。
 *
 * @author hwyz_leo
 */
@Data
public class CommGroupCreateRequest {

    @NotBlank(message = "群组名称不能为空")
    @Size(max = 64, message = "群组名称不得超过 64 字")
    private String name;

    /**
     * 群组类型：CAR_FRIEND / INTEREST
     */
    @NotBlank(message = "群组类型不能为空")
    private String groupType;

    /**
     * 绑定车系（EDD-MDM 车系 code）；车友群必填
     */
    @Size(max = 64, message = "车系标识不得超过 64 字")
    private String vehicleSeriesId;

    @Size(max = 255, message = "群组简介不得超过 255 字")
    private String description;

    @Size(max = 512, message = "封面地址不得超过 512 字")
    private String avatar;

    /**
     * 加入方式：FREE / REVIEW / INVITE / PRIVATE
     */
    @NotBlank(message = "加入方式不能为空")
    private String joinMode;

    /**
     * 成员上限（空则取全局默认 500）
     */
    private Integer memberLimit;

    /**
     * 群主用户标识（空则默认建群运营本人）
     */
    @Size(max = 64, message = "群主标识不得超过 64 字")
    private String ownerId;
}

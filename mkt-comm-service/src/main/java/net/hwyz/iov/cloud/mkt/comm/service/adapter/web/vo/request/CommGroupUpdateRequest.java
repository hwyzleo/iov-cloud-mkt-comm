package net.hwyz.iov.cloud.mkt.comm.service.adapter.web.vo.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 运营编辑群组请求（MKT-COMM-DSN-CR-002 US-027 / US-033）。
 *
 * @author hwyz_leo
 */
@Data
public class CommGroupUpdateRequest {

    @NotBlank(message = "群组名称不能为空")
    @Size(max = 64, message = "群组名称不得超过 64 字")
    private String name;

    @NotBlank(message = "群组类型不能为空")
    private String groupType;

    @Size(max = 64, message = "车系标识不得超过 64 字")
    private String vehicleSeriesId;

    @Size(max = 255, message = "群组简介不得超过 255 字")
    private String description;

    @Size(max = 512, message = "封面地址不得超过 512 字")
    private String avatar;

    @NotBlank(message = "加入方式不能为空")
    private String joinMode;

    private Integer memberLimit;
}

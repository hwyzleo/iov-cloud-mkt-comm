package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;

/**
 * 群组创建 / 编辑命令（运营端）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupCmd {

    private String groupId;

    private String name;

    private GroupType groupType;

    /**
     * 绑定车系（EDD-MDM 车系 code）；车友群必填
     */
    private String vehicleSeriesId;

    private String description;

    private String avatar;

    private GroupJoinMode joinMode;

    /**
     * 成员上限（空则取全局默认值）
     */
    private Integer memberLimit;

    /**
     * 群主用户标识（空则默认建群运营本人）
     */
    private String ownerId;

    /**
     * 当前操作人
     */
    private String operator;
}

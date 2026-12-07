package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 社区群组条目（探索页「社区群组」入口卡片/列表只读出参）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.3：仅返回正常状态且公开可见（非私密）的群组。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommunityGroupItemResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 群组业务标识
     */
    private String groupId;

    /**
     * 群组名称
     */
    private String name;

    /**
     * 群组类型：CAR_FRIEND 车友群 / INTEREST 兴趣圈
     */
    private String groupType;

    /**
     * 封面/头像地址
     */
    private String avatar;

    /**
     * 简介
     */
    private String description;

    /**
     * 成员数
     */
    private int memberCount;

    /**
     * 绑定车系（EDD-MDM 主数据标识，可空）
     */
    private String vehicleSeriesId;

    /**
     * 绑定车系展示名（EDD-MDM 只读引用，可空）
     */
    private String vehicleSeriesName;
}

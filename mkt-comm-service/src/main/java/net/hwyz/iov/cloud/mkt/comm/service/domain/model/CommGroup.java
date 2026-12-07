package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupJoinMode;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.GroupType;

import java.time.Instant;

/**
 * 社区群组（车友群 / 兴趣圈）。
 * <p>
 * MKT-COMM-DSN-CR-002 §13.2：车友群绑定车系车型（EDD-MDM 只读引用，不复制主数据）；
 * 成员上限默认 500，支持单群覆盖；成员数为冗余计数，加入前在事务内做原子上限校验。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommGroup {

    private Long id;

    /**
     * 群组业务标识
     */
    private String groupId;

    private String name;

    private GroupType groupType;

    /**
     * 绑定车系（EDD-MDM 车系 code）；兴趣圈为空
     */
    private String vehicleSeriesId;

    private String description;

    /**
     * 封面/头像地址
     */
    private String avatar;

    private GroupJoinMode joinMode;

    /**
     * 成员上限（缺省取全局默认值，支持单群覆盖）
     */
    private Integer memberLimit;

    /**
     * 当前成员数（冗余计数，随成员关系变更维护）
     */
    private Integer memberCount;

    /**
     * 群主用户标识
     */
    private String ownerId;

    private GroupStatus status;

    /**
     * 创建者（本期为运营；预留用户自建能力）
     */
    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 是否正常状态
     *
     * @return 是否正常
     */
    public boolean normal() {
        return status == GroupStatus.NORMAL;
    }

    /**
     * 是否已解散
     *
     * @return 是否已解散
     */
    public boolean disbanded() {
        return status == GroupStatus.DISBANDED;
    }

    /**
     * 是否已封禁
     *
     * @return 是否已封禁
     */
    public boolean banned() {
        return status == GroupStatus.BANNED;
    }

    /**
     * 是否可被列表/搜索/推荐发现（正常且非私密）
     *
     * @return 是否可发现
     */
    public boolean discoverable() {
        return normal() && joinMode != GroupJoinMode.PRIVATE;
    }

    /**
     * 是否达到成员上限
     *
     * @return 是否已满
     */
    public boolean full() {
        return memberCount != null && memberLimit != null && memberCount >= memberLimit;
    }
}

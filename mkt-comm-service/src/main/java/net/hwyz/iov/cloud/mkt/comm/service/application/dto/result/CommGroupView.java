package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 群组视图（列表 / 详情 / 运营管理共用）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommGroupView {

    private String groupId;

    private String name;

    /**
     * 群组类型：CAR_FRIEND 车友群 / INTEREST 兴趣圈
     */
    private String groupType;

    private String vehicleSeriesId;

    /**
     * 车系展示名（EDD-MDM 只读引用，主数据不可用时为空）
     */
    private String vehicleSeriesName;

    private String description;

    private String avatar;

    /**
     * 加入方式：FREE / REVIEW / INVITE / PRIVATE
     */
    private String joinMode;

    private int memberLimit;

    private int memberCount;

    private String ownerId;

    /**
     * 群主昵称（SEC-CIAM 只读引用，账号不可用或旧数据未命中时为空）
     */
    private String ownerName;

    private String status;

    /**
     * 当前用户与群组关系：NONE / PENDING / MEMBER / ADMIN / OWNER
     */
    private String relation;

    /**
     * 当前用户待审核申请标识（relation=PENDING 时有值）
     */
    private String pendingRequestId;

    /**
     * 当前用户在本群的禁言截止时间（UTC，未禁言为空）
     */
    private Instant mutedUntil;

    private Instant createdAt;

    private Instant updatedAt;
}

package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.BizType;

import java.time.Instant;

/**
 * 通用互动目标统计（非帖子目标；帖子计数仍在 {@code comm_post_stat}）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.2：计数隔离（INV-2）——活动互动不得写入 comm_post_stat、
 * 不得进入热榜/信息流/搜索/用户主页；评论数只计 VISIBLE。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommInteractionStat {

    private Long id;

    /**
     * 互动目标类型（当前为 ACTIVITY）
     */
    private BizType bizType;

    /**
     * 互动目标业务标识
     */
    private String bizId;

    private Long likeCount;

    private Long commentCount;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;
}

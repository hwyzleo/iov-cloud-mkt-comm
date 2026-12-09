package net.hwyz.iov.cloud.mkt.comm.api.vo.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 通用互动目标计数响应（只读）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.5.1：供 mkt-cms 读取活动互动数（活动列表/详情展示），
 * 计数口径固定为「有效点赞行」与「可见评论（VISIBLE）」。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InteractionCountResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 目标业务标识
     */
    private String bizId;

    /**
     * 有效点赞数（无统计数据时为 0，不返回 null）
     */
    private Long likeCount;

    /**
     * 可见评论数（仅计 VISIBLE，无统计数据时为 0）
     */
    private Long commentCount;
}

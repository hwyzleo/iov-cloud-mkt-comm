package net.hwyz.iov.cloud.mkt.comm.service.domain.interaction;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TargetType;

/**
 * 举报目标处理器（按举报目标类型分派归属人与下架动作）。
 * <p>
 * MKT-COMM-DSN-CR-007 §19.4：取代 {@code if (POST) else} 二元分支；
 * 举报目标只允许 {@code POST} / {@code COMMENT}（活动本体不可举报，应用层以 104011 拒绝）。
 *
 * @author hwyz_leo
 */
public interface ReportTargetHandler {

    /**
     * 举报目标类型
     *
     * @return 目标类型
     */
    TargetType targetType();

    /**
     * 目标归属人（用于拉黑校验）
     *
     * @param targetId 目标标识
     * @return 归属人
     */
    String ownerOf(String targetId);

    /**
     * 下架目标内容
     *
     * @param targetId 目标标识
     * @param operator 操作人
     */
    void offline(String targetId, String operator);
}

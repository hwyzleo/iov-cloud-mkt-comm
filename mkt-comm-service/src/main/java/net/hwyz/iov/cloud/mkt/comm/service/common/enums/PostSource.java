package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 帖子内容来源（MKT-COMM-DSN-CR-006 US-037）。
 * <p>
 * 用于区分用户端发布与运营后台发布，支撑内容管理的来源筛选与审计留痕；
 * 存量数据一律视为 {@link #USER}。来源不影响帖子状态机与审核口径。
 *
 * @author hwyz_leo
 */
public enum PostSource {

    /**
     * 用户端发布（先审后发）
     */
    USER,

    /**
     * 运营后台发布（免审直发）
     */
    OPERATOR
}

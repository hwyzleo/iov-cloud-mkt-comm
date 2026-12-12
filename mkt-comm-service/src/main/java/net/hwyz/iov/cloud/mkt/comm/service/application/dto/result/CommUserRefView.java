package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户引用视图（粉丝 / 关注列表 / 搜索用户域）。
 * <p>
 * MKT-COMM-DSN-CR-009：在 {@code userId} 基础上补齐展示字段 —— 昵称/头像来自 CIAM 只读批量
 * （缺失/降级置 {@code null}，不回退 {@code userId}），{@code followed} 为「当前查看者是否已关注
 * 该用户」的批量判定结果（未登录或缺省一律 {@code false}）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommUserRefView {

    /**
     * 用户业务标识
     */
    private String userId;

    /**
     * 昵称（CIAM 原值归一，可能为空）
     */
    private String nickname;

    /**
     * 头像地址（CIAM 原值归一，可能为空）
     */
    private String avatarUrl;

    /**
     * 当前查看者是否已关注该用户（未登录 / 无关系为 {@code false}）
     */
    private boolean followed;
}

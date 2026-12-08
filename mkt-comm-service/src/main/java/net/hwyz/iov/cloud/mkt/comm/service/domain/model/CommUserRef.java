package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户展示信息引用（SEC-CIAM 只读投影：仅昵称与头像，不复制用户资料）。
 * <p>
 * MKT-COMM-DSN-CR-004 §2：用户资料唯一权威源在 CIAM，comm 侧只存 {@code userId}，
 * 不落地昵称/头像冗余列，避免双写不一致与同步成本。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommUserRef {

    /**
     * 用户业务标识（SEC-CIAM 业务主键）
     */
    private String userId;

    /**
     * 昵称（CIAM 原值，可能为空）
     */
    private String nickname;

    /**
     * 头像地址（CIAM 原值，可能为空）
     */
    private String avatarUrl;
}

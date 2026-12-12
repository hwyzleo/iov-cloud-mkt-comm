package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 个人主页视图（US-011）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommProfileView {

    private String userId;

    /**
     * 昵称（SEC-CIAM 只读投影，可空；MKT-COMM-DSN-CR-010）
     */
    private String nickname;

    /**
     * 头像地址（SEC-CIAM 只读投影，可空；MKT-COMM-DSN-CR-010）
     */
    private String avatarUrl;

    private long postCount;

    private long followerCount;

    private long followeeCount;

    /**
     * 收藏数（仅统计仍可见的帖子；收藏不可见时返回 0，US-007 / US-012）
     */
    private long favoriteCount;

    private String profileVisibility;

    private String favoriteVisibility;

    private boolean self;

    private boolean followed;
}

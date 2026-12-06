package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;

import java.time.Instant;

/**
 * 用户隐私设置（US-012：主页可见性 + 收藏可见性）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommUserPrivacy {

    private Long id;

    private String userId;

    private ProfileVisibility profileVisibility;

    private FavoriteVisibility favoriteVisibility;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 缺省隐私设置（未设置时公开）
     *
     * @param userId 用户标识
     * @return 缺省设置
     */
    public static CommUserPrivacy defaults(String userId) {
        return CommUserPrivacy.builder()
                .userId(userId)
                .profileVisibility(ProfileVisibility.PUBLIC)
                .favoriteVisibility(FavoriteVisibility.PUBLIC)
                .build();
    }
}

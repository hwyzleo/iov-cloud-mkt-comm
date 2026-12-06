package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;

/**
 * 隐私可见性策略（US-011 / US-012）。
 * <p>
 * 主页：公开 / 仅关注者 / 仅自己；收藏：公开 / 仅自己。
 * 访问他人主页时按目标用户设置判定，不满足可见性直接隐藏内容。
 *
 * @author hwyz_leo
 */
public final class CommVisibilityPolicy {

    private CommVisibilityPolicy() {
    }

    /**
     * 是否可见目标用户主页
     *
     * @param visibility 主页可见性
     * @param self       是否本人
     * @param follower   访问者是否为关注者
     * @return 是否可见
     */
    public static boolean canViewProfile(ProfileVisibility visibility, boolean self, boolean follower) {
        if (self) {
            return true;
        }
        if (visibility == null) {
            return true;
        }
        return switch (visibility) {
            case PUBLIC -> true;
            case FOLLOWER -> follower;
            case PRIVATE -> false;
        };
    }

    /**
     * 是否可见目标用户收藏
     *
     * @param visibility 收藏可见性
     * @param self       是否本人
     * @return 是否可见
     */
    public static boolean canViewFavorites(FavoriteVisibility visibility, boolean self) {
        if (self) {
            return true;
        }
        return visibility == null || visibility == FavoriteVisibility.PUBLIC;
    }
}

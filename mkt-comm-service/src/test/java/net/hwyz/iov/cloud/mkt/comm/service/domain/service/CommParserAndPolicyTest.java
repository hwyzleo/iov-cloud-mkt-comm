package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.FavoriteVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.PostStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.ProfileVisibility;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPost;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 解析器、可见性策略与帖子状态机单元测试（US-001、US-009、US-010、US-012、US-022）。
 *
 * @author hwyz_leo
 */
@DisplayName("解析器与策略")
class CommParserAndPolicyTest {

    @Test
    @DisplayName("@提及解析：去重且保持出现顺序")
    void 提及解析() {
        assertEquals(List.of("u1", "u2"),
                List.copyOf(CommMentionParser.parse("@u1 你好 @u2 @u1")));
        assertTrue(CommMentionParser.parse("没有提及").isEmpty());
    }

    @Test
    @DisplayName("#话题#解析：去重且忽略空白")
    void 话题解析() {
        assertEquals(List.of("用车", "充电"), List.copyOf(CommTopicNameParser.parse("#用车# #充电# #用车#")));
        assertTrue(CommTopicNameParser.parse("无话题").isEmpty());
    }

    @Test
    @DisplayName("主页可见性：公开 / 仅关注者 / 仅自己")
    void 主页可见性() {
        assertTrue(CommVisibilityPolicy.canViewProfile(ProfileVisibility.PUBLIC, false, false));
        assertTrue(CommVisibilityPolicy.canViewProfile(ProfileVisibility.FOLLOWER, false, true));
        assertFalse(CommVisibilityPolicy.canViewProfile(ProfileVisibility.FOLLOWER, false, false));
        assertFalse(CommVisibilityPolicy.canViewProfile(ProfileVisibility.PRIVATE, false, true));
        assertTrue(CommVisibilityPolicy.canViewProfile(ProfileVisibility.PRIVATE, true, false));
    }

    @Test
    @DisplayName("收藏可见性：公开 / 仅自己")
    void 收藏可见性() {
        assertTrue(CommVisibilityPolicy.canViewFavorites(FavoriteVisibility.PUBLIC, false));
        assertFalse(CommVisibilityPolicy.canViewFavorites(FavoriteVisibility.PRIVATE, false));
        assertTrue(CommVisibilityPolicy.canViewFavorites(FavoriteVisibility.PRIVATE, true));
    }

    @Test
    @DisplayName("帖子状态机：编辑 / 审核 / 下架 / 恢复 / 删除")
    void 状态机() {
        assertTrue(CommPost.editable(PostStatus.PENDING_REVIEW));
        assertTrue(CommPost.editable(PostStatus.PUBLISHED));
        assertFalse(CommPost.editable(PostStatus.OFFLINE));
        assertTrue(CommPost.reviewable(PostStatus.PENDING_REVIEW));
        assertFalse(CommPost.reviewable(PostStatus.PUBLISHED));
        assertTrue(CommPost.offlinable(PostStatus.PUBLISHED));
        assertFalse(CommPost.offlinable(PostStatus.PENDING_REVIEW));
        assertTrue(CommPost.restorable(PostStatus.OFFLINE));
        assertTrue(CommPost.deletable(PostStatus.REJECTED));
        assertFalse(CommPost.deletable(PostStatus.DELETED));
    }
}

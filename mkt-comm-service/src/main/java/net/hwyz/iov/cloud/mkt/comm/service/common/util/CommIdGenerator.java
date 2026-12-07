package net.hwyz.iov.cloud.mkt.comm.service.common.util;

import cn.hutool.core.util.IdUtil;

/**
 * 社区业务标识生成器。
 * <p>
 * 标识由服务端生成，不使用客户端提交值作为权威标识；前缀与对象类型对应，便于排障与审计。
 *
 * @author hwyz_leo
 */
public final class CommIdGenerator {

    private static final int RANDOM_LENGTH = 20;

    private CommIdGenerator() {
    }

    /**
     * 帖子标识（cp_）
     */
    public static String postId() {
        return "cp_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 评论标识（cc_）
     */
    public static String commentId() {
        return "cc_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 话题标识（ct_）
     */
    public static String topicId() {
        return "ct_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 点赞标识（cl_）
     */
    public static String likeId() {
        return "cl_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 关注标识（cf_）
     */
    public static String followId() {
        return "cf_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 收藏标识（cfa_）
     */
    public static String favoriteId() {
        return "cfa_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 拉黑标识（cb_）
     */
    public static String blockId() {
        return "cb_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 通知标识（cn_）
     */
    public static String notificationId() {
        return "cn_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 举报标识（cr_）
     */
    public static String reportId() {
        return "cr_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 处置标识（cban_）
     */
    public static String banId() {
        return "cban_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 群组标识（cg_）
     */
    public static String groupId() {
        return "cg_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 群成员标识（cgm_）
     */
    public static String groupMemberId() {
        return "cgm_" + IdUtil.nanoId(RANDOM_LENGTH);
    }

    /**
     * 群加入申请标识（cjr_）
     */
    public static String groupJoinRequestId() {
        return "cjr_" + IdUtil.nanoId(RANDOM_LENGTH);
    }
}

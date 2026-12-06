package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 信息流类型（US-013）。
 *
 * @author hwyz_leo
 */
public enum FeedType {

    /**
     * 关注流：仅已关注用户发布的内容
     */
    FOLLOWING,

    /**
     * 推荐流：初版按最新流兜底
     */
    RECOMMEND,

    /**
     * 最新流：发布时间倒序
     */
    LATEST
}

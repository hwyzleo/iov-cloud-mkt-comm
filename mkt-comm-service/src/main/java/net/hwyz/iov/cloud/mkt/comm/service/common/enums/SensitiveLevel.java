package net.hwyz.iov.cloud.mkt.comm.service.common.enums;

/**
 * 敏感词等级（US-025）。
 *
 * @author hwyz_leo
 */
public enum SensitiveLevel {

    /**
     * 命中即拦截（拒绝提交）
     */
    BLOCK,

    /**
     * 命中转人工审核
     */
    MANUAL
}

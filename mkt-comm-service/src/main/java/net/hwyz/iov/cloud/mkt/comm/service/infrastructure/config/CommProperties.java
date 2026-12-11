package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;

/**
 * 社区子域配置（正文上限、九宫格张数与分页参数）。
 *
 * @author hwyz_leo
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "comm")
public class CommProperties {

    /**
     * 帖子正文长度上限（字符）
     */
    private int postMaxLength = 500;

    /**
     * 评论正文长度上限（字符）
     */
    private int commentMaxLength = 500;

    /**
     * 信息流图片展示上限（九宫格）
     */
    private int feedImageLimit = 9;

    /**
     * 楼中楼一次性返回回复条数上限
     */
    private int commentReplyLimit = 20;

    /**
     * 单张图片大小上限（字节）
     */
    private long imageMaxSizeBytes = 10L * 1024 * 1024;

    /**
     * 默认页大小
     */
    private int pageSizeDefault = 10;

    /**
     * 最大页大小
     */
    private int pageSizeMax = 50;

    /**
     * 群成员上限全局默认值（单群 member_limit 可覆盖，MKT-COMM-DSN-CR-002 修订补充 1）
     */
    private int groupMemberLimitDefault = 500;

    /**
     * 群成员上限允许的最大值（防止误配超大群）
     */
    private int groupMemberLimitMax = 5000;

    /**
     * 群禁言单次最长时长（分钟，默认 30 天）
     */
    private int groupMuteMaxMinutes = 43200;

    /**
     * 通用互动子域配置（MKT-COMM-DSN-CR-007 §19.7）
     */
    private Interaction interaction = new Interaction();

    /**
     * 互动子域配置（均带默认值，不硬编码在逻辑中）
     */
    @Data
    public static class Interaction {

        /**
         * 活动评论机审直通开关：false（默认）= 全量人工先审
         */
        private boolean activityCommentAutoPass = false;

        /**
         * 评论批量审核单次上限
         */
        private int commentBatchReviewLimit = 100;

        /**
         * 互动计数批量查询上限（与 mkt-cms 分页上限对齐）
         */
        private int countBatchLimit = 200;

        /**
         * 活动目标校验 Feign connect 超时（ms，上限 300）
         */
        private int cmsConnectTimeoutMs = 300;

        /**
         * 活动目标校验 Feign read 超时（ms，上限 300）
         */
        private int cmsReadTimeoutMs = 300;

        /**
         * 活动目标正向结果缓存 TTL（秒，上限 30；负向结果不缓存）
         */
        private int activityTargetCacheTtlSeconds = 10;

        /**
         * 活动目标缓存容量上限
         */
        private int activityTargetCacheMaxSize = 10000;
    }

    /**
     * 服务层聚合搜索配置（MKT-COMM-DSN-CR-008 §20.7）
     */
    private Search search = new Search();

    /**
     * 服务层聚合搜索配置
     */
    @Data
    public static class Search {

        /**
         * 关键词 trim 后最小长度（非法返回 104011），上限固定 64
         */
        private int keywordMinLength = 2;
    }

    /**
     * 启动期夹取越界配置（避免误配把写路径拖慢或让「刚下线活动」长时间仍可写）
     */
    @PostConstruct
    public void clampInteraction() {
        if (interaction.getCmsConnectTimeoutMs() <= 0 || interaction.getCmsConnectTimeoutMs() > 300) {
            interaction.setCmsConnectTimeoutMs(300);
        }
        if (interaction.getCmsReadTimeoutMs() <= 0 || interaction.getCmsReadTimeoutMs() > 300) {
            interaction.setCmsReadTimeoutMs(300);
        }
        if (interaction.getActivityTargetCacheTtlSeconds() < 0) {
            interaction.setActivityTargetCacheTtlSeconds(0);
        }
        if (interaction.getActivityTargetCacheTtlSeconds() > 30) {
            interaction.setActivityTargetCacheTtlSeconds(30);
        }
        if (interaction.getActivityTargetCacheMaxSize() <= 0) {
            interaction.setActivityTargetCacheMaxSize(10000);
        }
        if (interaction.getCommentBatchReviewLimit() <= 0) {
            interaction.setCommentBatchReviewLimit(100);
        }
        if (interaction.getCountBatchLimit() <= 0) {
            interaction.setCountBatchLimit(200);
        }
        // 关键词最小长度夹取到 [1, 64]，避免误配成 0（全量通配）或超过上限（永不可满足）
        if (search.getKeywordMinLength() < 1) {
            search.setKeywordMinLength(1);
        }
        if (search.getKeywordMinLength() > 64) {
            search.setKeywordMinLength(64);
        }
    }
}

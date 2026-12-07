package net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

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
}

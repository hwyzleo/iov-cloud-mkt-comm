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
}

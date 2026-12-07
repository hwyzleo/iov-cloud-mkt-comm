package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

/**
 * 探索页信息流不透明游标内容（服务端解析，调用方不得依赖格式）。
 * <p>
 * MKT-COMM-DSN-CR-003 §3：latest 锚定 {@code (createTime, id)}，
 * hot 锚定 {@code (score, createTime, id)}；热度分按浏览 + 点赞 + 评论实时计算，
 * 翻页允许轻微漂移。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public class CommFeedCursor {

    /**
     * 最新排序
     */
    public static final String TYPE_LATEST = "latest";

    /**
     * 热门排序
     */
    public static final String TYPE_HOT = "hot";

    /**
     * 排序类型：latest / hot
     */
    private final String type;

    /**
     * 热度分（仅 hot 有值）
     */
    private final Long score;

    /**
     * 排序键：创建时间
     */
    private final Instant createTime;

    /**
     * 排序键：主键标识
     */
    private final Long id;

    /**
     * 是否热门排序游标
     *
     * @return true 表示 hot
     */
    public boolean hot() {
        return TYPE_HOT.equals(type);
    }
}

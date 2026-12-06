package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 帖子统计（浏览量 / 点赞 / 评论 / 收藏 / 转发冗余计数，US-018）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommPostStat {

    private String postId;

    private Long viewCount;

    private Long likeCount;

    private Long commentCount;

    private Long favoriteCount;

    private Long shareCount;

    /**
     * 空统计（尚未回写时的缺省值）
     *
     * @param postId 帖子标识
     * @return 全零统计
     */
    public static CommPostStat empty(String postId) {
        return CommPostStat.builder()
                .postId(postId)
                .viewCount(0L)
                .likeCount(0L)
                .commentCount(0L)
                .favoriteCount(0L)
                .shareCount(0L)
                .build();
    }
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 活动互动单列指标（看板 additive 字段，MKT-COMM-DSN-CR-007 §19.5.3）。
 * <p>
 * 与看板既有「评论数/点赞量」严格隔离：活动互动不得混入帖子口径（INV-2）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommActivityInteractionView {

    private long commentCount;

    private long likeCount;
}

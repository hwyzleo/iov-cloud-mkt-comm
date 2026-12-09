package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 评论批量审核命令（MKT-COMM-DSN-CR-007 §19.5.3）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommCommentBatchReviewCmd {

    private List<String> commentIds;

    private Boolean approved;

    private String reason;

    private String operator;
}

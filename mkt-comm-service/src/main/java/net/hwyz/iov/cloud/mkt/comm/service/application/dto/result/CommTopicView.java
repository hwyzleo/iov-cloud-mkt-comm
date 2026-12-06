package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 话题视图（US-010 / US-024）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommTopicView {

    private String topicId;

    private String name;

    private String description;

    private String icon;

    private int postCount;

    private boolean top;

    private String status;

    private Instant createdAt;
}

package net.hwyz.iov.cloud.mkt.comm.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 敏感词视图（US-025）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommSensitiveWordView {

    private String word;

    private String category;

    private String level;

    private String status;

    private Instant createdAt;

    private Instant updatedAt;
}

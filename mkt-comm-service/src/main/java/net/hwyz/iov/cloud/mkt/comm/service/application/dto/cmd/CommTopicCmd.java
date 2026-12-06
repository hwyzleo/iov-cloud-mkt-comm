package net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;

/**
 * 话题创建 / 编辑命令（US-024）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommTopicCmd {

    private String topicId;

    private String name;

    private String description;

    private String icon;

    private Boolean top;

    private TopicStatus status;

    private String operator;
}

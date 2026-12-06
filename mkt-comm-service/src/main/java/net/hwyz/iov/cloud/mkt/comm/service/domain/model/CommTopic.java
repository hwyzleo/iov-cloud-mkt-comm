package net.hwyz.iov.cloud.mkt.comm.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;

import java.time.Instant;

/**
 * 社区话题（运营创建/编辑/置顶/封禁，US-010、US-024）。
 *
 * @author hwyz_leo
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CommTopic {

    private Long id;

    private String topicId;

    private String name;

    private String description;

    private String icon;

    private Integer postCount;

    private Boolean top;

    private TopicStatus status;

    private String createBy;

    private Instant createTime;

    private String modifyBy;

    private Instant modifyTime;

    /**
     * 是否已封禁（禁止新帖）
     *
     * @return 是否封禁
     */
    public boolean banned() {
        return status == TopicStatus.BANNED;
    }
}

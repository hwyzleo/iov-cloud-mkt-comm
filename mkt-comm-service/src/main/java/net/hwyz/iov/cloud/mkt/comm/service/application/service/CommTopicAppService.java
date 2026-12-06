package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommTopicCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommTopicView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.TopicStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommIdGenerator;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopic;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommTopicQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommTopicRepository;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * 社区话题应用服务（US-010 / US-024）。
 * <p>
 * 话题由运营创建/编辑/置顶/封禁；封禁后禁止新帖，存量帖子可查看。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommTopicAppService {

    private final CommTopicRepository topicRepository;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 运营话题列表（US-024）
     *
     * @param keyword 名称关键词（可空）
     * @param status  状态（可空）
     * @param page    页码
     * @param size    页大小
     * @return 话题分页
     */
    public CommPageView<CommTopicView> list(String keyword, TopicStatus status, Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommTopic> result = topicRepository.search(CommTopicQuery.builder()
                .keyword(CommGuard.optionalText(keyword, "关键词", 64))
                .status(status)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toTopicView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 话题详情
     *
     * @param topicId 话题标识
     * @return 话题视图
     */
    public CommTopicView detail(String topicId) {
        return CommViewAssembler.toTopicView(requireTopic(CommGuard.requireText(topicId, "话题标识", 64)));
    }

    /**
     * 创建话题（US-024）
     *
     * @param cmd 创建命令
     * @return 话题视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommTopicView create(CommTopicCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String name = CommGuard.requireText(cmd.getName(), "话题名称", 64);
        if (topicRepository.findByName(name).isPresent()) {
            throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION, "话题已存在: " + name);
        }
        Instant now = Instant.now(commClock);
        CommTopic topic = CommTopic.builder()
                .topicId(CommIdGenerator.topicId())
                .name(name)
                .description(CommGuard.optionalText(cmd.getDescription(), "话题简介", 255))
                .icon(CommGuard.optionalText(cmd.getIcon(), "话题图标", 512))
                .postCount(0)
                .top(Boolean.TRUE.equals(cmd.getTop()))
                .status(cmd.getStatus() == null ? TopicStatus.NORMAL : cmd.getStatus())
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        topicRepository.insert(topic);
        log.info("社区话题创建: topicId={}, name={}, operator={}", topic.getTopicId(), name, operator);
        return CommViewAssembler.toTopicView(topic);
    }

    /**
     * 编辑话题（US-024）
     *
     * @param cmd 编辑命令
     * @return 话题视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommTopicView update(CommTopicCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String topicId = CommGuard.requireText(cmd.getTopicId(), "话题标识", 64);
        CommTopic topic = requireTopic(topicId);
        if (StringUtils.hasText(cmd.getName())) {
            String name = CommGuard.requireText(cmd.getName(), "话题名称", 64);
            topicRepository.findByName(name)
                    .filter(existing -> !existing.getTopicId().equals(topicId))
                    .ifPresent(existing -> {
                        throw new CommException(CommErrorCode.COMM_DUPLICATE_OPERATION,
                                "话题名称已存在: " + name);
                    });
            topic.setName(name);
        }
        if (cmd.getDescription() != null) {
            topic.setDescription(CommGuard.optionalText(cmd.getDescription(), "话题简介", 255));
        }
        if (cmd.getIcon() != null) {
            topic.setIcon(CommGuard.optionalText(cmd.getIcon(), "话题图标", 512));
        }
        if (cmd.getTop() != null) {
            topic.setTop(cmd.getTop());
        }
        if (cmd.getStatus() != null) {
            topic.setStatus(cmd.getStatus());
        }
        topic.setModifyBy(operator);
        topic.setModifyTime(Instant.now(commClock));
        topicRepository.update(topic);
        log.info("社区话题编辑: topicId={}, operator={}", topicId, operator);
        return CommViewAssembler.toTopicView(topic);
    }

    /**
     * 置顶 / 取消置顶（US-024）
     *
     * @param topicId  话题标识
     * @param top      是否置顶
     * @param operator 操作人
     * @return 话题视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommTopicView top(String topicId, boolean top, String operator) {
        String operatorValue = CommGuard.requireOperator(operator);
        CommTopic topic = requireTopic(CommGuard.requireText(topicId, "话题标识", 64));
        topic.setTop(top);
        topic.setModifyBy(operatorValue);
        topic.setModifyTime(Instant.now(commClock));
        topicRepository.update(topic);
        log.info("社区话题置顶变更: topicId={}, top={}, operator={}", topic.getTopicId(), top, operatorValue);
        return CommViewAssembler.toTopicView(topic);
    }

    /**
     * 封禁话题（US-024）
     *
     * @param topicId  话题标识
     * @param operator 操作人
     * @return 话题视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommTopicView ban(String topicId, String operator) {
        String operatorValue = CommGuard.requireOperator(operator);
        CommTopic topic = requireTopic(CommGuard.requireText(topicId, "话题标识", 64));
        topic.setStatus(TopicStatus.BANNED);
        topic.setModifyBy(operatorValue);
        topic.setModifyTime(Instant.now(commClock));
        topicRepository.update(topic);
        log.info("社区话题封禁: topicId={}, operator={}", topic.getTopicId(), operatorValue);
        return CommViewAssembler.toTopicView(topic);
    }

    private CommTopic requireTopic(String topicId) {
        return topicRepository.findByTopicId(topicId)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_TOPIC_NOT_FOUND,
                        "话题不存在: " + topicId));
    }
}

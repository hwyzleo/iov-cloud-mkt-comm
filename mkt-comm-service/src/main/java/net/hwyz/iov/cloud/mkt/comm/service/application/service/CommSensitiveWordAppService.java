package net.hwyz.iov.cloud.mkt.comm.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.mkt.comm.service.application.assembler.CommViewAssembler;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.cmd.CommSensitiveWordCmd;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommPageView;
import net.hwyz.iov.cloud.mkt.comm.service.application.dto.result.CommSensitiveWordView;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.EnabledStatus;
import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.CommGuard;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWordQuery;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommSensitiveWordRepository;
import net.hwyz.iov.cloud.mkt.comm.service.domain.service.CommSensitiveWordFilter;
import net.hwyz.iov.cloud.mkt.comm.service.infrastructure.config.CommProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * 敏感词库应用服务（US-025）。
 * <p>
 * 增删改后立即刷新过滤器快照，保证即时生效。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommSensitiveWordAppService {

    private static final String DEFAULT_CATEGORY = "DEFAULT";

    private final CommSensitiveWordRepository sensitiveWordRepository;
    private final CommSensitiveWordFilter sensitiveWordFilter;
    private final CommProperties properties;
    private final Clock commClock;

    /**
     * 敏感词列表（物理分页）
     *
     * @param keyword 关键词
     * @param level   等级
     * @param status  状态
     * @param page    页码
     * @param size    页大小
     * @return 敏感词分页
     */
    public CommPageView<CommSensitiveWordView> list(String keyword, SensitiveLevel level,
                                                    EnabledStatus status, Integer page, Integer size) {
        int[] paging = CommGuard.requirePage(page, size,
                properties.getPageSizeDefault(), properties.getPageSizeMax());
        CommPage<CommSensitiveWord> result = sensitiveWordRepository.search(CommSensitiveWordQuery.builder()
                .keyword(CommGuard.optionalText(keyword, "关键词", 64))
                .level(level)
                .status(status)
                .page(paging[0])
                .size(paging[1])
                .build());
        return CommPageView.of(result.getItems().stream()
                        .map(CommViewAssembler::toSensitiveWordView).collect(Collectors.toList()),
                result.getTotal(), result.getPage(), result.getSize(), view -> view);
    }

    /**
     * 新增敏感词（US-025）
     *
     * @param cmd 新增命令
     * @return 敏感词视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommSensitiveWordView create(CommSensitiveWordCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String word = CommGuard.requireText(cmd.getWord(), "敏感词", 64);
        if (sensitiveWordRepository.findByWord(word).isPresent()) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_WORD_CONFLICT, "敏感词已存在: " + word);
        }
        Instant now = Instant.now(commClock);
        CommSensitiveWord entity = CommSensitiveWord.builder()
                .word(word)
                .category(categoryOf(cmd.getCategory()))
                .level(cmd.getLevel() == null ? SensitiveLevel.MANUAL : cmd.getLevel())
                .status(cmd.getStatus() == null ? EnabledStatus.ENABLED : cmd.getStatus())
                .createBy(operator)
                .createTime(now)
                .modifyBy(operator)
                .modifyTime(now)
                .build();
        if (!sensitiveWordRepository.insertIgnore(entity)) {
            throw new CommException(CommErrorCode.COMM_SENSITIVE_WORD_CONFLICT, "敏感词已存在: " + word);
        }
        sensitiveWordFilter.refresh();
        log.info("社区敏感词新增: word={}, level={}, operator={}", word, entity.getLevel(), operator);
        return CommViewAssembler.toSensitiveWordView(entity);
    }

    /**
     * 编辑敏感词（US-025）
     *
     * @param cmd 编辑命令
     * @return 敏感词视图
     */
    @Transactional(rollbackFor = Exception.class)
    public CommSensitiveWordView update(CommSensitiveWordCmd cmd) {
        String operator = CommGuard.requireOperator(cmd.getOperator());
        String word = CommGuard.requireText(cmd.getWord(), "敏感词", 64);
        CommSensitiveWord entity = sensitiveWordRepository.findByWord(word)
                .orElseThrow(() -> new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                        "敏感词不存在: " + word));
        if (cmd.getCategory() != null) {
            entity.setCategory(categoryOf(cmd.getCategory()));
        }
        if (cmd.getLevel() != null) {
            entity.setLevel(cmd.getLevel());
        }
        if (cmd.getStatus() != null) {
            entity.setStatus(cmd.getStatus());
        }
        entity.setModifyBy(operator);
        entity.setModifyTime(Instant.now(commClock));
        sensitiveWordRepository.update(entity);
        sensitiveWordFilter.refresh();
        log.info("社区敏感词编辑: word={}, operator={}", word, operator);
        return CommViewAssembler.toSensitiveWordView(entity);
    }

    /**
     * 删除敏感词（US-025）
     *
     * @param word     敏感词
     * @param operator 操作人
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String word, String operator) {
        String operatorValue = CommGuard.requireOperator(operator);
        if (sensitiveWordRepository.delete(CommGuard.requireText(word, "敏感词", 64)) == 0) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "敏感词不存在: " + word);
        }
        sensitiveWordFilter.refresh();
        log.info("社区敏感词删除: word={}, operator={}", word, operatorValue);
    }

    private String categoryOf(String category) {
        String value = CommGuard.optionalText(category, "分类", 32);
        return value == null ? DEFAULT_CATEGORY : value;
    }
}

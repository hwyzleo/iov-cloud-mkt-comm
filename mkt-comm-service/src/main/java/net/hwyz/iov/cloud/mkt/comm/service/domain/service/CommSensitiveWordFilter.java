package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.enums.SensitiveLevel;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.repository.CommSensitiveWordRepository;

import java.util.List;

/**
 * 敏感词过滤（US-003 / US-004 / US-025）。
 * <p>
 * 命中 BLOCK 级直接拦截提交；命中 MANUAL 级转人工审核。
 * 词库为运营配置表（数量有界），使用进程内快照缓存，运营增删改后调用 {@link #refresh()} 即时生效。
 *
 * @author hwyz_leo
 */
public class CommSensitiveWordFilter {

    private final CommSensitiveWordRepository sensitiveWordRepository;

    private volatile List<CommSensitiveWord> snapshot;

    public CommSensitiveWordFilter(CommSensitiveWordRepository sensitiveWordRepository) {
        this.sensitiveWordRepository = sensitiveWordRepository;
    }

    /**
     * 刷新词库快照（运营变更后调用）
     */
    public void refresh() {
        snapshot = null;
    }

    /**
     * 评估文本命中等级
     *
     * @param content 文本
     * @return 命中等级；null 表示未命中
     */
    public SensitiveLevel match(String content) {
        if (content == null || content.isEmpty()) {
            return null;
        }
        String normalized = content.toLowerCase();
        SensitiveLevel result = null;
        for (CommSensitiveWord word : enabledWords()) {
            String keyword = word.getWord() == null ? "" : word.getWord().trim().toLowerCase();
            if (keyword.isEmpty() || !normalized.contains(keyword)) {
                continue;
            }
            if (word.getLevel() == SensitiveLevel.BLOCK) {
                return SensitiveLevel.BLOCK;
            }
            result = SensitiveLevel.MANUAL;
        }
        return result;
    }

    private List<CommSensitiveWord> enabledWords() {
        List<CommSensitiveWord> current = snapshot;
        if (current == null) {
            current = List.copyOf(sensitiveWordRepository.findEnabled());
            snapshot = current;
        }
        return current;
    }
}

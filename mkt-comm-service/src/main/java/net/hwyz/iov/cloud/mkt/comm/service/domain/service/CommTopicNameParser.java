package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * #话题# 解析（US-001 / US-010）。
 * <p>
 * 语法：{@code #话题名#}，名称 1~32 字符且不含 # 与空白，按出现顺序去重。
 *
 * @author hwyz_leo
 */
public final class CommTopicNameParser {

    private static final Pattern TOPIC = Pattern.compile("#([^#\\s]{1,32})#");

    private CommTopicNameParser() {
    }

    /**
     * 解析文本中的话题名称
     *
     * @param content 文本
     * @return 去重后的话题名称（保持出现顺序）
     */
    public static Set<String> parse(String content) {
        Set<String> result = new LinkedHashSet<>();
        if (content == null || content.isEmpty()) {
            return result;
        }
        Matcher matcher = TOPIC.matcher(content);
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        return result;
    }
}

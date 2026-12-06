package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @提及解析（US-009）。
 * <p>
 * 语法：{@code @userId}，userId 由字母、数字、下划线、连字符组成，长度 ≤ 64；
 * 按出现顺序去重返回，解析只做识别，是否通知由调用方按拉黑关系过滤。
 *
 * @author hwyz_leo
 */
public final class CommMentionParser {

    private static final Pattern MENTION = Pattern.compile("@([A-Za-z0-9_-]{1,64})");

    private CommMentionParser() {
    }

    /**
     * 解析文本中的 @提及用户
     *
     * @param content 文本
     * @return 去重后的用户标识（保持出现顺序）
     */
    public static Set<String> parse(String content) {
        Set<String> result = new LinkedHashSet<>();
        if (content == null || content.isEmpty()) {
            return result;
        }
        Matcher matcher = MENTION.matcher(content);
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        return result;
    }
}

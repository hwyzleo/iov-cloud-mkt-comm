package net.hwyz.iov.cloud.mkt.comm.service.common.util;

import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 社区应用层通用校验。
 *
 * @author hwyz_leo
 */
public final class CommGuard {

    private CommGuard() {
    }

    /**
     * 校验并返回管理端操作人
     *
     * @param operator 操作人
     * @return 去空白后的操作人
     */
    public static String requireOperator(String operator) {
        if (!StringUtils.hasText(operator)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "无法从安全上下文识别操作人");
        }
        return operator.trim();
    }

    /**
     * 校验并返回登录用户标识（复用现有用户体系 userId）
     *
     * @param userId 用户标识
     * @return 去空白后的用户标识
     */
    public static String requireUserId(String userId) {
        if (!StringUtils.hasText(userId)) {
            throw new CommException(CommErrorCode.COMM_UNAUTHENTICATED, "该操作需要登录");
        }
        return userId.trim();
    }

    /**
     * 校验必填文本与最大长度
     *
     * @param value     文本
     * @param field     字段名
     * @param maxLength 最大长度
     * @return 去空白后的文本
     */
    public static String requireText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, field + " 不能为空");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    field + " 长度不得超过 " + maxLength);
        }
        return trimmed;
    }

    /**
     * 校验并归一化搜索关键词（MKT-COMM-DSN-CR-008 §20.3.1）
     * <p>
     * trim 后长度必须落在 {@code [minLength, 64]}，否则参数错误（复用 104011）；
     * 上限固定 64，与既有搜索/关键词入参口径一致。
     *
     * @param keyword   关键词
     * @param minLength 最小长度（配置项 comm.search.keyword-min-length）
     * @return 去空白后的关键词
     */
    public static String requireSearchKeyword(String keyword, int minLength) {
        String trimmed = requireText(keyword, "关键词", 64);
        if (trimmed.length() < minLength) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "关键词长度不得少于 " + minLength);
        }
        return trimmed;
    }

    /**
     * 校验可选文本长度
     *
     * @param value     文本
     * @param field     字段名
     * @param maxLength 最大长度
     * @return 去空白后的文本（空值返回 null）
     */
    public static String optionalText(String value, String field, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    field + " 长度不得超过 " + maxLength);
        }
        return trimmed;
    }

    /**
     * 校验翻页参数（page 从 0 开始）
     *
     * @param page        页码
     * @param size        页大小
     * @param defaultSize 默认页大小
     * @param maxSize     最大页大小
     * @return 归一化后的 [page, size]
     */
    public static int[] requirePage(Integer page, Integer size, int defaultSize, int maxSize) {
        int normalizedPage = page == null ? 0 : page;
        if (normalizedPage < 0) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "page 不能为负数");
        }
        int normalizedSize = size == null ? defaultSize : size;
        if (normalizedSize <= 0 || normalizedSize > maxSize) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "size 必须在 1 到 " + maxSize + " 之间");
        }
        return new int[]{normalizedPage, normalizedSize};
    }

    /**
     * 校验并归一化游标分页的 limit（缺省取默认值，超出上限报错）
     *
     * @param limit       每批条数
     * @param defaultSize 默认条数
     * @param maxSize     最大条数
     * @return 归一化后的条数
     */
    public static int requireLimit(Integer limit, int defaultSize, int maxSize) {
        int normalized = limit == null ? defaultSize : limit;
        if (normalized <= 0 || normalized > maxSize) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    "limit 必须在 1 到 " + maxSize + " 之间");
        }
        return normalized;
    }

    /**
     * 去重并校验非空集合
     *
     * @param values 集合
     * @param field  字段名
     * @param max    最大数量
     * @return 去重后的稳定顺序集合
     */
    public static Set<String> requireDistinctIds(Collection<String> values, String field, int max) {
        if (values == null || values.isEmpty()) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, field + " 不能为空");
        }
        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            result.add(requireText(value, field, 64));
        }
        if (result.size() > max) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT,
                    field + " 数量不得超过 " + max);
        }
        return result;
    }

    /**
     * 校验时间范围
     *
     * @param startAt 开始时间
     * @param endAt   结束时间
     */
    public static void validateTimeRange(Instant startAt, Instant endAt) {
        if (startAt != null && endAt != null && !endAt.isAfter(startAt)) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "结束时间必须晚于开始时间");
        }
    }

    /**
     * 解析枚举（空值返回缺省值，非法值抛参数错误）
     *
     * @param raw          原始值
     * @param type         枚举类型
     * @param defaultValue 缺省值
     * @param field        字段名
     * @param <E>          枚举类型
     * @return 枚举
     */
    public static <E extends Enum<E>> E parseEnum(String raw, Class<E> type, E defaultValue, String field) {
        if (!StringUtils.hasText(raw)) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, field + " 取值不支持: " + raw);
        }
    }
}

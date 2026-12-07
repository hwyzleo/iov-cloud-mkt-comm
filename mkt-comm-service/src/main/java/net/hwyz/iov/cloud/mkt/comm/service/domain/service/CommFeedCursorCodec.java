package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommErrorCode;
import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.HexSha256;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommFeedCursor;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Base64;

/**
 * 探索页信息流 keyset 游标编解码器。
 * <p>
 * MKT-COMM-DSN-CR-003 §3：游标格式为
 * {@code Base64URL(payload + "\n" + sha256(payload)[0:16])}，
 * payload 为 {@code v1 + 排序键 + type}；与 mkt-cms {@code ExploreCursorCodec} 同构，无密钥。
 * 游标非法/被篡改/版本不识别统一返回参数错误，不返回异常数据。
 *
 * @author hwyz_leo
 */
public class CommFeedCursorCodec {

    private static final String VERSION = "v1";

    private static final String SEPARATOR = "\n";

    private static final int PARTS = 6;

    private static final int CHECKSUM_LENGTH = 16;

    /**
     * 编码 latest 游标
     *
     * @param createTime 最后一条创建时间
     * @param id         最后一条主键标识
     * @return 不透明游标
     */
    public String encodeLatest(Instant createTime, Long id) {
        return encode(CommFeedCursor.TYPE_LATEST, "", createTime, id);
    }

    /**
     * 编码 hot 游标
     *
     * @param score      最后一条热度分
     * @param createTime 最后一条创建时间
     * @param id         最后一条主键标识
     * @return 不透明游标
     */
    public String encodeHot(long score, Instant createTime, Long id) {
        return encode(CommFeedCursor.TYPE_HOT, String.valueOf(score), createTime, id);
    }

    /**
     * 解码并校验游标
     *
     * @param token 不透明游标
     * @return 游标内容
     */
    public CommFeedCursor decode(String token) {
        if (!StringUtils.hasText(token)) {
            throw invalid();
        }
        String decoded;
        try {
            decoded = new String(Base64.getUrlDecoder().decode(token.trim()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw invalid();
        }
        String[] parts = decoded.split(SEPARATOR, -1);
        if (parts.length != PARTS || !VERSION.equals(parts[0])) {
            throw invalid();
        }
        String payload = String.join(SEPARATOR, parts[0], parts[1], parts[2], parts[3], parts[4]);
        if (!HexSha256.ofUtf8(payload).substring(0, CHECKSUM_LENGTH).equals(parts[5])) {
            throw invalid();
        }
        String type = parts[1];
        String scorePart = parts[2];
        if (!CommFeedCursor.TYPE_LATEST.equals(type) && !CommFeedCursor.TYPE_HOT.equals(type)) {
            throw invalid();
        }
        Long score = null;
        if (CommFeedCursor.TYPE_HOT.equals(type)) {
            try {
                score = Long.parseLong(scorePart);
            } catch (NumberFormatException e) {
                throw invalid();
            }
            if (score < 0) {
                throw invalid();
            }
        } else if (!scorePart.isEmpty()) {
            throw invalid();
        }
        Instant createTime;
        try {
            createTime = Instant.parse(parts[3]);
        } catch (DateTimeParseException e) {
            throw invalid();
        }
        long id;
        try {
            id = Long.parseLong(parts[4]);
        } catch (NumberFormatException e) {
            throw invalid();
        }
        if (id <= 0) {
            throw invalid();
        }
        return new CommFeedCursor(type, score, createTime, id);
    }

    private String encode(String type, String score, Instant createTime, Long id) {
        if (createTime == null || id == null || id <= 0) {
            throw new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "游标排序键不完整");
        }
        String payload = String.join(SEPARATOR, VERSION, type, score, createTime.toString(),
                String.valueOf(id));
        String checksum = HexSha256.ofUtf8(payload).substring(0, CHECKSUM_LENGTH);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((payload + SEPARATOR + checksum).getBytes(StandardCharsets.UTF_8));
    }

    private CommException invalid() {
        return new CommException(CommErrorCode.COMM_INVALID_ARGUMENT, "游标格式非法");
    }
}

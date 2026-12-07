package net.hwyz.iov.cloud.mkt.comm.service.domain.service;

import net.hwyz.iov.cloud.mkt.comm.service.common.exception.CommException;
import net.hwyz.iov.cloud.mkt.comm.service.common.util.HexSha256;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommFeedCursor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 探索页信息流 keyset 游标编解码测试（MKT-COMM-DSN-CR-003 §3）。
 *
 * @author hwyz_leo
 */
@DisplayName("信息流游标 - 往返/篡改/版本/类型")
class CommFeedCursorCodecTest {

    private static final Instant TIME = Instant.parse("2026-12-07T10:00:00Z");

    private final CommFeedCursorCodec codec = new CommFeedCursorCodec();

    @Test
    @DisplayName("latest 往返保持 createTime/id")
    void 最新往返() {
        CommFeedCursor cursor = codec.decode(codec.encodeLatest(TIME, 42L));
        assertEquals(CommFeedCursor.TYPE_LATEST, cursor.getType());
        assertNull(cursor.getScore());
        assertEquals(TIME, cursor.getCreateTime());
        assertEquals(42L, cursor.getId());
    }

    @Test
    @DisplayName("hot 往返保持 score/createTime/id")
    void 热门往返() {
        CommFeedCursor cursor = codec.decode(codec.encodeHot(30L, TIME, 42L));
        assertEquals(CommFeedCursor.TYPE_HOT, cursor.getType());
        assertEquals(30L, cursor.getScore());
        assertEquals(TIME, cursor.getCreateTime());
        assertEquals(42L, cursor.getId());
    }

    @Test
    @DisplayName("篡改游标内容导致校验失败")
    void 篡改() {
        String token = codec.encodeLatest(TIME, 42L);
        String tampered = token.substring(0, token.length() - 3) + "AAA";
        assertThrows(CommException.class, () -> codec.decode(tampered));
    }

    @Test
    @DisplayName("空游标、非 Base64、结构缺失一律拒绝")
    void 畸形() {
        assertThrows(CommException.class, () -> codec.decode(null));
        assertThrows(CommException.class, () -> codec.decode(""));
        assertThrows(CommException.class, () -> codec.decode("   "));
        assertThrows(CommException.class, () -> codec.decode("not-base64!!"));
        assertThrows(CommException.class, () -> codec.decode(Base64.getUrlEncoder().withoutPadding()
                .encodeToString("v1\nlatest".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    @DisplayName("非 v1 版本即使校验位正确也拒绝")
    void 版本() {
        assertThrows(CommException.class, () -> codec.decode(token("v2", "latest", "", TIME.toString(), "42")));
    }

    @Test
    @DisplayName("类型与排序键不匹配、id/时间非法一律拒绝")
    void 排序键合法性() {
        assertThrows(CommException.class, () -> codec.decode(token("v1", "latest", "30", TIME.toString(), "42")));
        assertThrows(CommException.class, () -> codec.decode(token("v1", "hot", "", TIME.toString(), "42")));
        assertThrows(CommException.class, () -> codec.decode(token("v1", "hot", "-1", TIME.toString(), "42")));
        assertThrows(CommException.class, () -> codec.decode(token("v1", "latest", "", TIME.toString(), "0")));
        assertThrows(CommException.class, () -> codec.decode(token("v1", "latest", "", "not-a-time", "42")));
        assertThrows(CommException.class, () -> codec.decode(token("v1", "recommend", "", TIME.toString(), "42")));
    }

    /**
     * 构造校验位正确的自定义 payload，用于验证「格式合法但语义非法」被拒绝
     */
    private String token(String version, String type, String score, String createTime, String id) {
        String payload = String.join("\n", version, type, score, createTime, id);
        String checksum = HexSha256.ofUtf8(payload).substring(0, 16);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((payload + "\n" + checksum).getBytes(StandardCharsets.UTF_8));
    }
}

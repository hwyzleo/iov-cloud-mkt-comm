package net.hwyz.iov.cloud.mkt.comm.service.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * SHA-256 工具（游标校验位计算）。
 * <p>
 * 仅用于游标内容完整性校验，不是数字签名：游标不承载越权数据，
 * 服务间接口的信任边界由网关/APP 侧签名负责（MKT-COMM-DSN-CR-003 §2）。
 *
 * @author hwyz_leo
 */
public final class HexSha256 {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private HexSha256() {
    }

    /**
     * 计算 UTF-8 文本的 SHA-256 小写十六进制摘要
     *
     * @param text 文本
     * @return 64 位小写十六进制摘要
     */
    public static String ofUtf8(String text) {
        try {
            byte[] hashed = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            char[] out = new char[hashed.length * 2];
            for (int i = 0; i < hashed.length; i++) {
                int value = hashed[i] & 0xFF;
                out[i * 2] = HEX[value >>> 4];
                out[i * 2 + 1] = HEX[value & 0x0F];
            }
            return new String(out);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}

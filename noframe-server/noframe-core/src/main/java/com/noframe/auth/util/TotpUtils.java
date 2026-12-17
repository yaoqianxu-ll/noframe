package com.noframe.auth.util;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * TOTP（RFC 6238）工具：Base32 密钥、动态码生成与校验。
 */
public final class TotpUtils {

    private static final char[] BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".toCharArray();
    private static final int[] BASE32_LOOKUP = new int[128];
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int DEFAULT_DIGITS = 6;
    private static final int DEFAULT_PERIOD_SECONDS = 30;

    static {
        Arrays.fill(BASE32_LOOKUP, -1);
        for (int i = 0; i < BASE32.length; i++) {
            BASE32_LOOKUP[BASE32[i]] = i;
            BASE32_LOOKUP[Character.toLowerCase(BASE32[i])] = i;
        }
    }

    private TotpUtils() {
    }

    /**
     * 生成 160 位随机密钥（Base32，不含填充）。
     */
    public static String generateSecret() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return encodeBase32(bytes).replace("=", "");
    }

    /**
     * 生成供身份验证器扫描的 otpauth URI。
     */
    public static String otpauthUri(String issuer, String account, String secret) {
        String label = urlEncode(issuer + ":" + account);
        return "otpauth://totp/" + label
                + "?secret=" + secret
                + "&issuer=" + urlEncode(issuer)
                + "&algorithm=SHA1&digits=" + DEFAULT_DIGITS
                + "&period=" + DEFAULT_PERIOD_SECONDS;
    }

    /**
     * 校验动态码，允许前后各一个 30 秒窗口，容忍客户端时钟偏差。
     */
    public static boolean verify(String secret, String code) {
        if (secret == null || code == null) {
            return false;
        }
        String normalized = code.replaceAll("[^0-9]", "");
        if (normalized.length() != DEFAULT_DIGITS) {
            return false;
        }
        long timeStep = System.currentTimeMillis() / 1000 / DEFAULT_PERIOD_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            String expected = generateCode(secret, timeStep + offset, DEFAULT_DIGITS);
            if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                    normalized.getBytes(StandardCharsets.US_ASCII))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 按时间步生成动态码，供校验与单元测试使用。
     */
    public static String generateCode(String secret, long timeStep, int digits) {
        byte[] key = decodeBase32(secret);
        long counter = timeStep;
        byte[] data = ByteBuffer.allocate(8).putLong(counter).array();
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, digits);
            return String.format("%0" + digits + "d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("生成动态码失败", e);
        }
    }

    public static String encodeBase32(byte[] data) {
        StringBuilder builder = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte value : data) {
            buffer = (buffer << 8) | (value & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                bitsLeft -= 5;
                builder.append(BASE32[(buffer >> bitsLeft) & 0x1F]);
            }
        }
        if (bitsLeft > 0) {
            buffer <<= (5 - bitsLeft);
            builder.append(BASE32[buffer & 0x1F]);
        }
        while (builder.length() % 8 != 0) {
            builder.append('=');
        }
        return builder.toString();
    }

    public static byte[] decodeBase32(String secret) {
        if (secret == null) {
            throw new IllegalArgumentException("密钥不能为空");
        }
        String normalized = secret.replaceAll("[\\s=-]", "");
        ByteArrayOutputStream out = new ByteArrayOutputStream(normalized.length() * 5 / 8);
        int buffer = 0;
        int bitsLeft = 0;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            int value = c < 128 ? BASE32_LOOKUP[c] : -1;
            if (value < 0) {
                throw new IllegalArgumentException("密钥包含非法字符");
            }
            buffer = (buffer << 5) | value;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bitsLeft -= 8;
                out.write((buffer >> bitsLeft) & 0xFF);
            }
        }
        return out.toByteArray();
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

package com.noframe.auth.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpUtilsTest {

    /** RFC 6238 SHA1 测试密钥：ASCII "12345678901234567890" */
    private static final String SECRET = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"; // gitleaks:allow RFC 6238 公开测试向量

    @Test
    void shouldMatchRfc6238Sha1Vectors() {
        assertEquals("94287082", TotpUtils.generateCode(SECRET, 59 / 30, 8));
        assertEquals("07081804", TotpUtils.generateCode(SECRET, 1111111109 / 30, 8));
        assertEquals("14050471", TotpUtils.generateCode(SECRET, 1111111111 / 30, 8));
        assertEquals("89005924", TotpUtils.generateCode(SECRET, 1234567890 / 30, 8));
        assertEquals("69279037", TotpUtils.generateCode(SECRET, 2000000000 / 30, 8));
        assertEquals("65353130", TotpUtils.generateCode(SECRET, 20000000000L / 30, 8));
    }

    @Test
    void shouldGenerateSixDigitCode() {
        assertEquals("287082", TotpUtils.generateCode(SECRET, 59 / 30, 6));
    }

    @Test
    void shouldVerifyCurrentCodeButRejectWrongCode() {
        long step = System.currentTimeMillis() / 1000 / 30;
        String code = TotpUtils.generateCode(SECRET, step, 6);
        assertTrue(TotpUtils.verify(SECRET, code));
        assertFalse(TotpUtils.verify(SECRET, "000000"));
    }

    @Test
    void shouldRoundTripBase32() {
        byte[] raw = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
        String encoded = TotpUtils.encodeBase32(raw);
        assertEquals(SECRET, encoded);
        assertEquals("12345678901234567890",
                new String(TotpUtils.decodeBase32(encoded), StandardCharsets.US_ASCII));
    }

    @Test
    void shouldIgnoreSpacesAndPaddingWhenDecoding() {
        assertEquals("12345678901234567890",
                new String(TotpUtils.decodeBase32(SECRET.toLowerCase() + " ===="), StandardCharsets.US_ASCII));
    }
}

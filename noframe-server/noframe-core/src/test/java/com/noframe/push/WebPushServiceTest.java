package com.noframe.push;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.push.service.WebPushService;
import nl.martijndwars.webpush.PushService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebPushServiceTest {

    @Test
    void shouldGenerateUsableVapidKeyPair() {
        WebPushService service = new WebPushService(null, null, null, new ObjectMapper());

        Map<String, String> keys = service.generateKeys();

        assertEquals(87, keys.get("publicKey").length());
        assertTrue(keys.get("privateKey").length() >= 42);
        assertDoesNotThrow(() -> new PushService(
                keys.get("publicKey"), keys.get("privateKey"), "mailto:test@noframe.local"));
    }
}

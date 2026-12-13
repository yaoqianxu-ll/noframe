package com.noframe.common.service;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * IP 属地解析测试。
 */
class IpLocationServiceTest {

    private static IpLocationService service;

    @BeforeAll
    static void setUp() {
        service = new IpLocationService();
        service.init();
    }

    @Test
    void shouldResolvePrivateIp() {
        assertEquals("本地", service.lookupProvince("127.0.0.1"));
        assertEquals("本地", service.lookupProvince("192.168.1.10"));
        assertEquals("本地", service.lookupProvince("172.20.1.1"));
    }

    @Test
    void shouldResolveChinaProvince() {
        String location = service.lookupProvince("114.114.114.114");
        assertNotNull(location);
        assertEquals("江苏", location);
    }

    @Test
    void shouldIgnoreInvalidIp() {
        assertNull(service.lookupProvince("not-an-ip"));
        assertNull(service.lookupProvince(""));
    }
}

package com.noframe.observability;

import com.noframe.chat.netty.NettyChatSessionRegistry;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * WebSocket 在线用户指标。
 */
@Component
public class ChatMetrics {

    public ChatMetrics(MeterRegistry registry, NettyChatSessionRegistry sessionRegistry) {
        Gauge.builder("noframe.chat.online.users", sessionRegistry,
                        sessions -> sessions.onlineUserIds().size())
                .description("当前 WebSocket 在线用户数")
                .register(registry);
    }
}

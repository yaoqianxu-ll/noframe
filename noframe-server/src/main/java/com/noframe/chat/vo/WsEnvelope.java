package com.noframe.chat.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * WebSocket 统一帧格式。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WsEnvelope {

    private String type;

    private Object data;

    private Long timestamp;

    public WsEnvelope(String type, Object data) {
        this(type, data, System.currentTimeMillis());
    }
}

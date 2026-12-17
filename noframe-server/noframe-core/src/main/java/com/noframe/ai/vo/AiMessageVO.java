package com.noframe.ai.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * AI 会话消息。
 */
@Data
public class AiMessageVO {

    private Long id;

    private String role;

    private String content;

    private List<Map<String, Object>> sources;

    private String model;

    private LocalDateTime createTime;
}

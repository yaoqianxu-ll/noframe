package com.noframe.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AI 功能状态。
 */
@Data
@Schema(description = "AI 功能状态")
public class AiStatusVO {

    private Boolean enabled;

    private Boolean searchEnabled;

    private Boolean chatEnabled;

    private Boolean indexing;

    private Long chunkCount;

    private String chatModel;

    private String lastMessage;

    private String lastRunAt;
}

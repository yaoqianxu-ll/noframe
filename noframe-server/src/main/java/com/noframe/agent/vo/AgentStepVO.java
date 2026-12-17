package com.noframe.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 执行步骤。
 */
@Data
@Schema(description = "Agent 执行步骤")
public class AgentStepVO {

    private Long id;

    private Integer seq;

    private String stepType;

    private String toolName;

    private String arguments;

    private String result;

    private String status;

    private String message;

    private LocalDateTime createTime;
}

package com.noframe.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Agent 运行详情。
 */
@Data
@Schema(description = "Agent 运行")
public class AgentRunVO {

    private Long id;

    private Long userId;

    private String agentType;

    private String action;

    private String targetType;

    private String targetIds;

    private String goal;

    /** SITE / FREE */
    private String sourceMode;

    private String model;

    private String status;

    private String summary;

    /** 结构化的变更预览：fields / payload / warnings / merge 等 */
    private Map<String, Object> preview;

    private Map<String, Object> result;

    /** 详情接口返回的执行步骤 */
    private List<AgentStepVO> steps;

    private String error;

    private LocalDateTime confirmTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

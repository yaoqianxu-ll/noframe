package com.noframe.agent.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI Agent 执行步骤：完整记录工具调用参数、结果与预览生成过程。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_agent_step")
public class AiAgentStep extends BaseEntity {

    private Long runId;

    private Integer seq;

    /** TOOL / MESSAGE / PREVIEW / APPLY / ERROR */
    private String stepType;

    private String toolName;

    private String argumentsJson;

    private String resultJson;

    /** OK / FAILED */
    private String status;

    private String message;
}

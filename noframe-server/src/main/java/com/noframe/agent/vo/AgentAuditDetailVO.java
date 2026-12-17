package com.noframe.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Agent 写操作审计详情：包含变更前后完整内容。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Agent 写操作审计详情")
public class AgentAuditDetailVO extends AgentAuditVO {

    private String beforeJson;

    private String afterJson;
}

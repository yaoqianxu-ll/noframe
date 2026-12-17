package com.noframe.agent.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI Agent 写操作审计：每次确认落库都记录变更前后内容与执行结果。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_agent_audit")
public class AiAgentAudit extends BaseEntity {

    private Long runId;

    private Long userId;

    private String action;

    private String targetType;

    private Long targetId;

    private String beforeJson;

    private String afterJson;

    private Integer success;

    private String error;

    private String clientIp;
}

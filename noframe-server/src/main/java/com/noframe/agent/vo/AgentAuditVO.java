package com.noframe.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 写操作审计记录。
 */
@Data
@Schema(description = "Agent 写操作审计")
public class AgentAuditVO {

    private Long id;

    private Long runId;

    private Long userId;

    private String action;

    private String targetType;

    private Long targetId;

    private Integer success;

    private String error;

    private String clientIp;

    private LocalDateTime createTime;
}

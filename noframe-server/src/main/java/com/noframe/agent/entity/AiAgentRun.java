package com.noframe.agent.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * AI Agent 运行记录。一次运行只生成一份预览，作者确认后才落库。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_agent_run")
public class AiAgentRun extends BaseEntity {

    private Long userId;

    /** WRITING / ORGANIZING */
    private String agentType;

    /** WRITE_ARTICLE / ORGANIZE_ARTICLE / ORGANIZE_NOTE / MERGE_NOTES */
    private String action;

    /** ARTICLE / NOTE */
    private String targetType;

    /** 目标内容 ID，逗号分隔 */
    private String targetIds;

    private String goal;

    /** 写作来源：SITE 结合站内资料 / FREE 自由创作 */
    private String sourceMode;

    private String model;

    /** RUNNING / APPLYING / PREVIEW / CONFIRMED / CANCELLED / FAILED */
    private String status;

    private String summary;

    private String previewJson;

    /** 预览生成时的目标内容哈希，确认时用于冲突检测 */
    private String baseHash;

    private String resultJson;

    private String error;

    private LocalDateTime confirmTime;
}

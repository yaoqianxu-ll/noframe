package com.noframe.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 创建一次 Agent 运行。
 */
@Data
@Schema(description = "Agent 运行请求")
public class AgentRunRequest {

    /** WRITING / ORGANIZING */
    @NotBlank(message = "Agent 类型不能为空")
    @Size(max = 20, message = "Agent 类型不正确")
    private String agentType;

    /** WRITE_ARTICLE / ORGANIZE_ARTICLE / ORGANIZE_NOTE / MERGE_NOTES */
    @NotBlank(message = "动作不能为空")
    @Size(max = 40, message = "动作不正确")
    private String action;

    /** 写作润色或整理的目标文章 */
    private Long articleId;

    /** 整理目标笔记 */
    private Long noteId;

    /** 合并后的目标笔记 */
    private Long targetNoteId;

    /** 待合并的重复笔记 */
    private List<Long> sourceNoteIds;

    @Size(max = 2000, message = "目标描述不能超过2000个字符")
    private String goal;

    /** 写作来源：FREE 自由创作 / SITE 结合站内资料；仅写作 Agent 使用 */
    @Size(max = 20, message = "创作来源不正确")
    private String sourceMode;
}

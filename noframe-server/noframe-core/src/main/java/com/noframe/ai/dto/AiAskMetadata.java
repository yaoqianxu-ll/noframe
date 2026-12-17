package com.noframe.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 前端携带的技能选择上下文。服务端仍会重新校验技能归属与可用性。
 */
@Data
@Schema(description = "AI 对话元数据")
public class AiAskMetadata {

    @Size(max = 64, message = "技能名称过长")
    private String selectedSkill;

    @Size(max = 32, message = "技能来源过长")
    private String selectedSkillSource;

    @Size(max = 128, message = "技能指令过长")
    private String skillCommand;

    @Size(max = 500, message = "技能检索词过长")
    private String skillQuery;
}

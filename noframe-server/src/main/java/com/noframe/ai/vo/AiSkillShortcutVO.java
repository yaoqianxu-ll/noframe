package com.noframe.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 斜杠命令快捷提示。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "AI 技能快捷指令")
public class AiSkillShortcutVO extends AiSkillVO {

    private String command;

    private boolean installed;

    private String keyword;
}

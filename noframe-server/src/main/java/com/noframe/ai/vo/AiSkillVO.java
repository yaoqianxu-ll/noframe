package com.noframe.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AI 技能展示信息。不包含技能正文、磁盘路径或其他用户的技能信息。
 */
@Data
@Schema(description = "AI 技能")
public class AiSkillVO {

    private String id;

    private String name;

    private String description;

    private String source;

    private int resourceCount;

    /** system / user */
    private String scope;

    private boolean deletable;

    private String installedAt;
}

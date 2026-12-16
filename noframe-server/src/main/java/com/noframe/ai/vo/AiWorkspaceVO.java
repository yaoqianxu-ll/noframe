package com.noframe.ai.vo;

import lombok.Data;

import java.util.List;

/**
 * 数字分身独立工作台启动数据。
 */
@Data
public class AiWorkspaceVO {

    private AiPersonaVO persona;

    private List<AiSuggestionVO> suggestions;

    private List<AiConversationVO> conversations;

    private Long activeConversationId;

    private List<AiMessageVO> messages;

    private List<AiMemoryVO> memories;

    private List<AiSkillVO> skills;

    private List<AiSkillShortcutVO> skillShortcuts;

    private String model;

    private Boolean memoryEnabled;
}

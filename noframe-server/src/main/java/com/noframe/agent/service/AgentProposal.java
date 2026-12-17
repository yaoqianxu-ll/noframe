package com.noframe.agent.service;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Agent 工具可生成的落库提案。工具阶段只生成提案，不直接写库。
 */
@Data
@Builder
public class AgentProposal {

    /** CREATE_ARTICLE / UPDATE_ARTICLE / UPDATE_NOTE / MERGE_NOTES */
    private String applyType;

    private Long articleId;

    private Long noteId;

    private Long targetNoteId;

    private List<Long> sourceNoteIds;

    private String title;

    private String subtitle;

    private String summary;

    private String content;

    private Long categoryId;

    private List<Long> tagIds;

    /** 需要新建的标签名称，确认落库时一并创建 */
    private List<String> newTagNames;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    /** Agent 对本次修改的说明 */
    private String note;
}

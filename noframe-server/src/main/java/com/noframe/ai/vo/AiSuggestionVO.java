package com.noframe.ai.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 工作台推荐问题。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiSuggestionVO {

    private String id;

    private String label;

    private String prompt;
}

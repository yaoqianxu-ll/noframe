package com.noframe.ai.vo;

import lombok.Data;

/**
 * 对话沉淀为草稿后的结果。
 */
@Data
public class AiDistillResultVO {

    private String type;

    private Long id;

    private String title;

    private String url;

    private String message;
}

package com.noframe.tag.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 标签 VO。
 */
@Data
@Schema(description = "标签")
public class TagVO {

    private Long id;

    private String name;

    private String slug;
}

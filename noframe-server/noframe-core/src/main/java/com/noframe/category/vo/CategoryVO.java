package com.noframe.category.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 分类 VO。
 */
@Data
@Schema(description = "分类")
public class CategoryVO {

    private Long id;

    private String name;

    private String slug;

    private String description;

    private String type;

    private Integer sort;

    private Integer status;
}

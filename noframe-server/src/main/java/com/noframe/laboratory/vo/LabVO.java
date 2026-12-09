package com.noframe.laboratory.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 实验室项目 VO。
 */
@Data
@Schema(description = "实验室项目")
public class LabVO {

    private Long id;

    private String title;

    private String slug;

    private String summary;

    private String cover;

    private String content;

    private String category;

    private List<String> techStack;

    private String demoUrl;

    private Integer status;

    private Integer sort;

    private Long viewCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

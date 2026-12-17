package com.noframe.laboratory.vo;

import com.noframe.laboratory.dto.LabDemoConfig;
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

    /** EXTERNAL / HTML / WASM */
    private String runtime;

    /** 仅在详情 / 后台编辑时返回 */
    private LabDemoConfig demo;

    private Integer status;

    private Integer sort;

    private Long viewCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

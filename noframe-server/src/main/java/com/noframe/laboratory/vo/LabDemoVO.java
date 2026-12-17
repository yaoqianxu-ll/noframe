package com.noframe.laboratory.vo;

import com.noframe.laboratory.dto.LabDemoConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 实验室可玩化演示配置（前端沙箱渲染使用）。
 */
@Data
@Schema(description = "实验室交互演示配置")
public class LabDemoVO {

    private Long id;

    private String slug;

    private String title;

    private String summary;

    private String runtime;

    private LabDemoConfig demo;

    private LocalDateTime updateTime;
}

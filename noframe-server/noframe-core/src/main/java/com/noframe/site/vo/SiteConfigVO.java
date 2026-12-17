package com.noframe.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 站点配置项 VO。
 */
@Data
@Schema(description = "站点配置项")
public class SiteConfigVO {

    private Long id;

    private String configGroup;

    private String configKey;

    private String configValue;

    private String configType;

    private String description;

    private Integer sort;
}

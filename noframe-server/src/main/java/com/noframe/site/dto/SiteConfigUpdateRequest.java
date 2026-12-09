package com.noframe.site.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量更新站点配置请求。
 */
@Data
@Schema(description = "批量更新站点配置")
public class SiteConfigUpdateRequest {

    @NotEmpty(message = "配置项不能为空")
    @Valid
    private List<ConfigItem> configs;

    @Data
    @Schema(description = "单个配置项")
    public static class ConfigItem {

        @jakarta.validation.constraints.NotBlank(message = "配置键不能为空")
        private String configKey;

        private String configValue;
    }
}

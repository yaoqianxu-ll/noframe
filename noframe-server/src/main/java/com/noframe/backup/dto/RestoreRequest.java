package com.noframe.backup.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 恢复备份请求：必须输入完整文件名以二次确认。
 */
@Data
@Schema(description = "恢复备份请求")
public class RestoreRequest {

    @NotBlank(message = "请输入完整备份文件名以确认恢复")
    @Schema(description = "确认文件名，必须与待恢复文件一致")
    private String confirm;
}

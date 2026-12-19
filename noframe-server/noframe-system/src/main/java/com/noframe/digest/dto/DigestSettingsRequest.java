package com.noframe.digest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 站长日报调度设置请求。
 */
@Data
@Schema(description = "站长日报调度设置请求")
public class DigestSettingsRequest {

    @NotNull(message = "请选择是否启用站长日报")
    @Schema(description = "是否启用每日自动生成")
    private Boolean enabled;

    @NotBlank(message = "请填写每日生成时间")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "生成时间格式必须为 HH:mm")
    @Schema(description = "每日生成时间（HH:mm）", example = "09:00")
    private String time;
}

package com.noframe.digest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 站长日报调度设置。
 */
@Data
@Schema(description = "站长日报调度设置")
public class DigestSettingsVO {

    @Schema(description = "是否启用每日自动生成")
    private Boolean enabled;

    @Schema(description = "每日生成时间（HH:mm）", example = "09:00")
    private String time;
}

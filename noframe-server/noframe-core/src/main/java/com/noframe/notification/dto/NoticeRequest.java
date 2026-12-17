package com.noframe.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 公告 / 通知新增与编辑请求。
 */
@Data
@Schema(description = "公告 / 通知")
public class NoticeRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过200个字符")
    private String title;

    private String content;

    @Pattern(regexp = "NOTICE|ANNOUNCEMENT|ACTIVITY", message = "通知类型不正确")
    private String type = "NOTICE";
}

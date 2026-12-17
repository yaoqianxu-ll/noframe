package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户头像上传凭证请求。
 */
@Data
@Schema(description = "头像上传凭证")
public class AvatarUploadPolicyRequest {

    @NotBlank(message = "文件名不能为空")
    private String fileName;

    @NotBlank(message = "文件类型不能为空")
    private String fileType;

    @NotNull(message = "文件大小不能为空")
    @Min(value = 1, message = "文件大小不正确")
    @Max(value = 20971520, message = "头像不能超过20MB")
    private Long fileSize;
}

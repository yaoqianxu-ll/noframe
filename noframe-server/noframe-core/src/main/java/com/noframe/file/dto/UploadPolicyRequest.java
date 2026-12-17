package com.noframe.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 申请上传凭证请求。
 */
@Data
@Schema(description = "申请文件上传凭证")
public class UploadPolicyRequest {

    @NotBlank(message = "文件名不能为空")
    private String fileName;

    @NotBlank(message = "文件类型不能为空")
    private String fileType;

    @NotNull(message = "文件大小不能为空")
    @Min(value = 1, message = "文件大小不正确")
    @Max(value = 104857600, message = "文件大小不能超过100MB")
    private Long fileSize;

    @NotBlank(message = "文件分类不能为空")
    @Pattern(regexp = "logo|avatar|banner|article|project|laboratory|notes|attachments|chat", message = "文件分类不正确")
    private String category;

    @Schema(description = "所属业务，可选")
    private String business;
}

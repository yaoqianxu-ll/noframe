package com.noframe.file.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 上传完成回调请求。
 */
@Data
@Schema(description = "上传完成，保存文件记录")
public class CompleteUploadRequest {

    @NotBlank(message = "上传凭证不能为空")
    private String ticket;
}

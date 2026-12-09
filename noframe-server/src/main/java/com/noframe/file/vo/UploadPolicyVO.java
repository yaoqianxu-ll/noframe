package com.noframe.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 上传凭证。
 */
@Data
@Schema(description = "文件上传凭证")
public class UploadPolicyVO {

    @Schema(description = "存储模式：oss / local")
    private String provider;

    @Schema(description = "上传地址")
    private String uploadUrl;

    @Schema(description = "请求方法")
    private String method;

    @Schema(description = "表单字段（OSS PostObject）")
    private Map<String, String> fields;

    @Schema(description = "对象 Key")
    private String objectKey;

    @Schema(description = "上传完成后的公开地址")
    private String publicUrl;

    @Schema(description = "一次性上传凭证")
    private String ticket;

    @Schema(description = "凭证过期时间戳（毫秒）")
    private Long expiresAt;
}

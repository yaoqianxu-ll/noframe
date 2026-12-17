package com.noframe.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 使用邀请码加入文章协作。
 */
@Data
@Schema(description = "加入文章协作")
public class ArticleJoinRequest {

    @NotBlank(message = "邀请码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "邀请码为6位数字")
    private String code;
}

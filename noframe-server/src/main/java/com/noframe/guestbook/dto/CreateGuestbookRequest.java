package com.noframe.guestbook.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发表留言请求。
 */
@Data
@Schema(description = "发表留言")
public class CreateGuestbookRequest {

    @NotBlank(message = "留言内容不能为空")
    @Size(min = 1, max = 1000, message = "留言内容长度需在 1 到 1000 个字符之间")
    private String content;
}

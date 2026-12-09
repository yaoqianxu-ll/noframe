package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料请求。
 */
@Data
@Schema(description = "修改个人资料")
public class UpdateProfileRequest {

    @Size(min = 1, max = 32, message = "昵称长度需在1到32个字符之间")
    private String nickname;

    @Size(max = 500, message = "头像地址过长")
    private String avatar;

    @Size(max = 500, message = "个人简介不能超过500个字符")
    private String bio;
}

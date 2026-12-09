package com.noframe.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 更新用户角色请求。
 */
@Data
@Schema(description = "更新用户角色")
public class UpdateUserRoleRequest {

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "USER|ADMIN|SUPER_ADMIN", message = "角色编码不正确")
    private String roleCode;
}

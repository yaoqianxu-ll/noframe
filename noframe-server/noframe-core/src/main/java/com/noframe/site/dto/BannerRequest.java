package com.noframe.site.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Banner 新增 / 编辑请求。
 */
@Data
@Schema(description = "Banner 数据")
public class BannerRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 128, message = "标题不能超过128个字符")
    private String title;

    @Size(max = 255, message = "副标题不能超过255个字符")
    private String subtitle;

    @Size(max = 500, message = "图片地址过长")
    private String imageUrl;

    @Size(max = 500, message = "移动端图片地址过长")
    private String mobileImageUrl;

    @Size(max = 500, message = "跳转地址过长")
    private String linkUrl;

    @Pattern(regexp = "_self|_blank", message = "跳转方式不正确")
    private String linkTarget = "_self";

    @NotBlank(message = "展示位置不能为空")
    @Size(max = 32, message = "展示位置过长")
    private String position;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer sort;

    private Integer status;
}

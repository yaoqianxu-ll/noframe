package com.noframe.digest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 站长日报详情（含渲染后的 HTML 正文，用于后台预览）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "站长日报详情")
public class DailyDigestDetailVO extends DailyDigestVO {

    @Schema(description = "渲染后的日报正文 HTML")
    private String contentHtml;
}

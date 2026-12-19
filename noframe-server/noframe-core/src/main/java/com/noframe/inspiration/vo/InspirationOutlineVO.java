package com.noframe.inspiration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 生成的写作提纲。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AI 生成的写作提纲")
public class InspirationOutlineVO {

    @Schema(description = "拟定的文章标题")
    private String title;

    @Schema(description = "Markdown 写作提纲")
    private String outline;
}

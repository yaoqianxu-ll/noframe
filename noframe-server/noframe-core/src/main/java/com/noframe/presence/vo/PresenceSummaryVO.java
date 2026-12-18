package com.noframe.presence.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 此刻在线摘要。
 */
@Data
@Schema(description = "此刻在线摘要")
public class PresenceSummaryVO {

    @Schema(description = "当前在线人数")
    private int online;

    @Schema(description = "正在读的文章（按人数降序，最多 5 条）")
    private List<ReadingVO> reading = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "正在读的文章")
    public static class ReadingVO {

        @Schema(description = "文章标题")
        private String title;

        @Schema(description = "文章路径")
        private String path;

        @Schema(description = "正在读该文章的人数")
        private int count;
    }
}

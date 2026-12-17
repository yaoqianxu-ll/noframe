package com.noframe.archive.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 归档中的某个月份分组。
 */
@Data
@Schema(description = "归档月份")
public class ArchiveMonthVO {

    /** 月份 1-12 */
    private int month;

    /** 该月文章数量 */
    private long count;

    private List<ArchiveItemVO> articles;
}

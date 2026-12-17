package com.noframe.archive.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 归档中的某个年份分组。
 */
@Data
@Schema(description = "归档年份")
public class ArchiveYearVO {

    private int year;

    /** 该年文章数量 */
    private long count;

    private List<ArchiveMonthVO> months;
}

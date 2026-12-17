package com.noframe.archive.vo;

import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 归档中的单篇文章。
 */
@Data
@Schema(description = "归档文章")
public class ArchiveItemVO {

    private Long id;

    private String title;

    private String slug;

    private LocalDateTime publishTime;

    /** 分类名称，未分类时为空字符串 */
    private String categoryName;

    /** 分类 ID，未分类时为空 */
    private Long categoryId;

    /** 文章标签，无标签时为空列表 */
    private List<TagVO> tags;
}

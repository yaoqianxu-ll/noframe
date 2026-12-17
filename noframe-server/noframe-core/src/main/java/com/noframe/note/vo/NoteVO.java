package com.noframe.note.vo;

import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 笔记 VO。
 */
@Data
@Schema(description = "笔记")
public class NoteVO {

    private Long id;

    private String title;

    private String slug;

    private String summary;

    private String content;

    private Long categoryId;

    private String categoryName;

    private String categorySlug;

    private List<TagVO> tags;

    private Integer status;

    private Long viewCount;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 详情页双向链接渲染映射（仅详情接口返回） */
    private List<NoteLinkVO> wikiLinks;
}

package com.noframe.project.vo;

import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作品 VO。
 */
@Data
@Schema(description = "作品")
public class ProjectVO {

    private Long id;

    private String title;

    private String slug;

    private String summary;

    private String cover;

    private String content;

    private List<String> techStack;

    private List<TagVO> tags;

    private String githubUrl;

    private String demoUrl;

    private Integer status;

    private Integer isFeatured;

    private Integer sort;

    private Long viewCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

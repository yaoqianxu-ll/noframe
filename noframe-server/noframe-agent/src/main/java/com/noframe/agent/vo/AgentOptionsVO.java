package com.noframe.agent.vo;

import com.noframe.category.entity.BlogCategory;
import com.noframe.tag.entity.BlogTag;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Agent 工作台初始化数据。
 */
@Data
@Schema(description = "Agent 工作台选项")
public class AgentOptionsVO {

    private boolean aiReady;

    private String model;

    /** 当前用户是否可整理笔记（仅管理员） */
    private boolean noteEnabled;

    private List<ArticleOption> articles;

    private List<NoteOption> notes;

    private List<TagOption> tags;

    private List<CategoryOption> categories;

    @Data
    public static class ArticleOption {
        private Long id;
        private String title;
        private Integer status;
        private Integer reviewStatus;
        private String updateTime;
    }

    @Data
    public static class NoteOption {
        private Long id;
        private String title;
        private Integer status;
        private String updateTime;
    }

    @Data
    public static class TagOption {
        private Long id;
        private String name;

        public static TagOption of(BlogTag tag) {
            TagOption option = new TagOption();
            option.setId(tag.getId());
            option.setName(tag.getName());
            return option;
        }
    }

    @Data
    public static class CategoryOption {
        private Long id;
        private String name;
        private String type;

        public static CategoryOption of(BlogCategory category) {
            CategoryOption option = new CategoryOption();
            option.setId(category.getId());
            option.setName(category.getName());
            option.setType(category.getType());
            return option;
        }
    }
}

package com.noframe.note.vo;

import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 笔记知识图谱。
 */
@Data
@Schema(description = "笔记知识图谱")
public class NoteGraphVO {

    private List<Node> nodes;

    private List<Edge> edges;

    @Data
    @Schema(description = "图谱节点")
    public static class Node {

        private Long id;

        private String slug;

        private String title;

        private String summary;

        private Long categoryId;

        private String categoryName;

        private List<TagVO> tags;

        private Integer degree;

        private Long viewCount;

        private LocalDateTime publishTime;
    }

    @Data
    @Schema(description = "图谱连线")
    public static class Edge {

        private Long source;

        private Long target;

        private Integer weight;
    }
}

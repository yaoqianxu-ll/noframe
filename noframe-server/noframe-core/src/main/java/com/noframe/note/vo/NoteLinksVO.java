package com.noframe.note.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 笔记链接关系（出链、反链与未解析链接）。
 */
@Data
@Schema(description = "笔记链接关系")
public class NoteLinksVO {

    private List<NoteLinkVO> outgoing;

    private List<NoteBacklinkVO> backlinks;

    private List<NoteLinkVO> unresolved;
}

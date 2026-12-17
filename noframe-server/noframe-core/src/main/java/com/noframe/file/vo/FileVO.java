package com.noframe.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文件记录 VO。
 */
@Data
@Schema(description = "文件记录")
public class FileVO {

    private Long id;

    private String fileName;

    private String fileType;

    private Long fileSize;

    private String objectKey;

    private String url;

    private String category;

    private Long uploadUserId;

    private String business;

    private LocalDateTime createTime;
}

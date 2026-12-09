package com.noframe.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_file")
public class SysFile extends BaseEntity {

    private String fileName;

    private String fileType;

    private Long fileSize;

    private String objectKey;

    private String url;

    private String category;

    private Long uploadUserId;

    private String business;
}

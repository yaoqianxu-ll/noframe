package com.noframe.site.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Banner 实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_banner")
public class SysBanner extends BaseEntity {

    private String title;

    private String subtitle;

    private String imageUrl;

    private String mobileImageUrl;

    private String linkUrl;

    private String linkTarget;

    private String position;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer sort;

    private Integer status;

    private Long clickCount;
}

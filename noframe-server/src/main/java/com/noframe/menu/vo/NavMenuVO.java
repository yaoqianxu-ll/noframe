package com.noframe.menu.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前台导航菜单 VO。
 */
@Data
@Schema(description = "导航菜单")
public class NavMenuVO {

    private Long id;

    private String label;

    private String path;

    private String icon;

    /** 导航分组：main 主站 / explore 探索 */
    private String groupName;

    private Integer sort;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

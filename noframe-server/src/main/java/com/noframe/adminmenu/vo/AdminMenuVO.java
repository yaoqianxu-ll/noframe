package com.noframe.adminmenu.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理端菜单树节点。
 */
@Data
@Schema(description = "后台菜单")
public class AdminMenuVO {

    private Long id;

    private Long parentId;

    private String label;

    /**
     * 前端路由 name，分组菜单为空。
     */
    private String routeName;

    private String icon;

    private Integer sort;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private List<AdminMenuVO> children = new ArrayList<>();
}

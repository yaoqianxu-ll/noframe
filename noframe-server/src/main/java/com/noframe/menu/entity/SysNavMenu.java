package com.noframe.menu.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 前台导航菜单实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_nav_menu")
public class SysNavMenu extends BaseEntity {

    private String label;

    private String path;

    private String icon;

    /** 导航分组：main 主站 / explore 探索 */
    private String groupName;

    private Integer sort;

    private Integer status;
}

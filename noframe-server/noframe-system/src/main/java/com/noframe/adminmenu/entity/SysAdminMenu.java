package com.noframe.adminmenu.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理端（后台）菜单实体。
 * 与前台导航 sys_nav_menu 完全独立，互不影响。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_admin_menu")
public class SysAdminMenu extends BaseEntity {

    private Long parentId;

    private String label;

    private String routeName;

    private String icon;

    private Integer sort;

    private Integer status;
}

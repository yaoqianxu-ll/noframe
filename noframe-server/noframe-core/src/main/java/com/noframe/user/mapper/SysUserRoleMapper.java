package com.noframe.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.user.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /**
     * 查询所有启用中的管理员 / 超级管理员用户 ID（用于管理端通知推送）。
     */
    @Select("SELECT DISTINCT ur.user_id FROM sys_user_role ur "
            + "INNER JOIN sys_role r ON r.id = ur.role_id "
            + "INNER JOIN sys_user u ON u.id = ur.user_id "
            + "WHERE r.code IN ('ADMIN', 'SUPER_ADMIN') AND u.status = 1")
    List<Long> selectActiveAdminUserIds();
}

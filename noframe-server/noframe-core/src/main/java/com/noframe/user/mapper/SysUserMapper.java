package com.noframe.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 查询启用中且已绑定邮箱的管理员 / 超级管理员（用于管理端邮件通知）。
     */
    @Select("SELECT DISTINCT u.* FROM sys_user u "
            + "INNER JOIN sys_user_role ur ON ur.user_id = u.id "
            + "INNER JOIN sys_role r ON r.id = ur.role_id "
            + "WHERE r.code IN ('ADMIN', 'SUPER_ADMIN') AND u.status = 1 "
            + "AND u.email IS NOT NULL AND u.email <> ''")
    List<SysUser> selectActiveAdminsWithEmail();
}

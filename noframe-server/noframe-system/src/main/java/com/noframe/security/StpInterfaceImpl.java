package com.noframe.security;

import cn.dev33.satoken.stp.StpInterface;
import com.noframe.user.entity.SysPermission;
import com.noframe.user.entity.SysRole;
import com.noframe.user.mapper.SysPermissionMapper;
import com.noframe.user.mapper.SysRoleMapper;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sa-Token 角色与权限数据源。
 */
@Component
public class StpInterfaceImpl implements StpInterface {

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    public StpInterfaceImpl(SysRoleMapper roleMapper, SysPermissionMapper permissionMapper) {
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        Long userId = Long.valueOf(String.valueOf(loginId));
        return permissionMapper.selectByUserId(userId).stream().map(SysPermission::getCode).toList();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        Long userId = Long.valueOf(String.valueOf(loginId));
        return roleMapper.selectByUserId(userId).stream().map(SysRole::getCode).toList();
    }
}

package com.noframe.user.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.auth.entity.SysLoginLog;
import com.noframe.auth.mapper.SysLoginLogMapper;
import com.noframe.auth.vo.LoginLogVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.user.entity.SysRole;
import com.noframe.user.entity.SysUser;
import com.noframe.user.entity.SysUserRole;
import com.noframe.user.mapper.SysRoleMapper;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
import com.noframe.user.vo.AvatarReviewVO;
import com.noframe.user.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户管理服务（后台）。
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final com.noframe.auth.service.AuthService authService;

    public PageResult<UserVO> pageUsers(long page, long pageSize, String keyword, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .orderByDesc(SysUser::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getEmail, trimmed).or().like(SysUser::getNickname, trimmed));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<UserVO> records = result.getRecords().stream().map(authService::buildUserVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    public UserVO getUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return authService.buildUserVO(user);
    }

    public void updateStatus(Long id, Integer status) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        Long currentUserId = StpUtil.getLoginIdAsLong();
        if (currentUserId.equals(id)) {
            throw new BusinessException("不能修改自己的账号状态");
        }
        List<String> targetRoles = roleMapper.selectByUserId(id).stream().map(SysRole::getCode).toList();
        if ((targetRoles.contains("ADMIN") || targetRoles.contains("SUPER_ADMIN") || targetRoles.contains("READONLY"))
                && !StpUtil.hasRole("SUPER_ADMIN")) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有超级管理员可以操作管理员账号");
        }
        userMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getStatus, status));
        if (status == 0) {
            StpUtil.logout(id);
        }
    }

    @Transactional
    public void updateRole(Long id, String roleCode) {
        if (!StpUtil.hasRole("SUPER_ADMIN")) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有超级管理员可以分配角色");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (id.longValue() == StpUtil.getLoginIdAsLong() && !"SUPER_ADMIN".equals(roleCode)) {
            throw new BusinessException("不能降低自己的角色权限");
        }
        SysRole role = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, roleCode));
        if (role == null) {
            throw new BusinessException("角色不存在");
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        SysUserRole relation = new SysUserRole();
        relation.setUserId(id);
        relation.setRoleId(role.getId());
        userRoleMapper.insert(relation);
        StpUtil.logout(id);
    }

    public PageResult<AvatarReviewVO> pageAvatarReviews(long page, long pageSize) {
        Page<SysUser> result = userMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getAvatarReviewStatus, 1)
                        .orderByAsc(SysUser::getAvatarSubmitTime));
        List<AvatarReviewVO> records = result.getRecords().stream().map(user -> {
            AvatarReviewVO vo = new AvatarReviewVO();
            vo.setUserId(user.getId());
            vo.setNickname(user.getNickname());
            vo.setEmail(user.getEmail());
            vo.setAvatar(user.getAvatar());
            vo.setPendingAvatar(user.getPendingAvatar());
            vo.setAvatarSubmitTime(user.getAvatarSubmitTime());
            return vo;
        }).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    @Transactional
    public void reviewAvatar(Long userId, Integer status) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (user.getAvatarReviewStatus() == null || user.getAvatarReviewStatus() != 1) {
            throw new BusinessException("该用户没有待审核的头像");
        }
        LambdaUpdateWrapper<SysUser> wrapper = new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getAvatarSubmitTime, null);
        if (status == 1) {
            if (!StringUtils.hasText(user.getPendingAvatar())) {
                throw new BusinessException("待审核头像为空");
            }
            wrapper.set(SysUser::getAvatar, user.getPendingAvatar())
                    .set(SysUser::getPendingAvatar, "")
                    .set(SysUser::getAvatarReviewStatus, 0);
        } else {
            wrapper.set(SysUser::getPendingAvatar, "")
                    .set(SysUser::getAvatarReviewStatus, 2);
        }
        userMapper.update(null, wrapper);
    }

    public PageResult<LoginLogVO> pageLoginLogs(long page, long pageSize, String email, Integer success) {
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<SysLoginLog>()
                .orderByDesc(SysLoginLog::getCreateTime);
        if (StringUtils.hasText(email)) {
            wrapper.like(SysLoginLog::getEmail, email.trim());
        }
        if (success != null) {
            wrapper.eq(SysLoginLog::getSuccess, success);
        }
        Page<SysLoginLog> result = loginLogMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<LoginLogVO> records = result.getRecords().stream().map(log -> {
            LoginLogVO vo = new LoginLogVO();
            vo.setId(log.getId());
            vo.setEmail(log.getEmail());
            vo.setIp(log.getIp());
            vo.setUserAgent(log.getUserAgent());
            vo.setDeviceType(log.getDeviceType());
            vo.setOsName(log.getOsName());
            vo.setOsVersion(log.getOsVersion());
            vo.setBrowserName(log.getBrowserName());
            vo.setLoginType(log.getLoginType());
            vo.setSuccess(log.getSuccess());
            vo.setMessage(log.getMessage());
            vo.setCreateTime(log.getCreateTime());
            return vo;
        }).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }
}

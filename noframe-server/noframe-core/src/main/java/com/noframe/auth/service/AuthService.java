package com.noframe.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.auth.dto.AdminLoginRequest;
import com.noframe.auth.dto.ChangeEmailRequest;
import com.noframe.auth.dto.ChangePasswordRequest;
import com.noframe.auth.dto.ChangeUsernameRequest;
import com.noframe.auth.dto.CodeLoginRequest;
import com.noframe.auth.dto.PasswordLoginRequest;
import com.noframe.auth.dto.RegisterRequest;
import com.noframe.auth.dto.ResetPasswordRequest;
import com.noframe.auth.dto.SetPasswordRequest;
import com.noframe.auth.dto.TwoFactorLoginRequest;
import com.noframe.auth.dto.TwoFactorRecoveryVerifyRequest;
import com.noframe.auth.dto.UpdateProfileRequest;
import com.noframe.auth.entity.SysLoginLog;
import com.noframe.auth.mapper.SysLoginLogMapper;
import com.noframe.auth.util.DeviceUtils;
import com.noframe.auth.vo.LoginDeviceVO;
import com.noframe.auth.vo.LoginVO;
import com.noframe.auth.vo.TwoFactorRecoverySendVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.mq.AdminReviewMailEvent;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.user.entity.SysRole;
import com.noframe.user.entity.SysUser;
import com.noframe.user.entity.SysUserRole;
import com.noframe.user.mapper.SysRoleMapper;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
import com.noframe.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 认证与账号服务。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final EmailCodeService emailCodeService;
    private final LoginDeviceService loginDeviceService;
    private final PasswordEncoder passwordEncoder;
    private final TwoFactorService twoFactorService;
    private final AdminNotificationService adminNotificationService;
    private final AdminReviewMailEventPublisher adminReviewMailEventPublisher;

    @Transactional
    public LoginVO register(RegisterRequest request, String ip, String userAgent) {
        emailCodeService.verifyCode(request.getEmail(), "REGISTER", request.getCode());
        if (userMapper.exists(new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, request.getEmail()))) {
            throw new BusinessException(ResultCode.CONFLICT, "该邮箱已注册");
        }
        String username = request.getUsername().trim();
        if (userMapper.exists(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username))) {
            throw new BusinessException(ResultCode.CONFLICT, "该用户名已被占用");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPasswordSet(1);
        String nickname = request.getNickname();
        user.setNickname(nickname == null || nickname.isBlank() ? username : nickname.trim());
        user.setAvatar("");
        user.setBio("");
        user.setStatus(1);
        userMapper.insert(user);

        SysRole userRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getCode, "USER"));
        if (userRole == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "系统角色未初始化");
        }
        SysUserRole relation = new SysUserRole();
        relation.setUserId(user.getId());
        relation.setRoleId(userRole.getId());
        userRoleMapper.insert(relation);

        adminNotificationService.notifyAdmins("USER_REGISTER", "新用户注册",
                "用户「" + user.getNickname() + "」（" + user.getUsername() + " / " + user.getEmail()
                        + "）注册了账号",
                "USER", user.getId(), "/users");

        return issueToken(user, ip, userAgent, "REGISTER");
    }

    /**
     * 管理端用户名密码登录：仅 ADMIN / SUPER_ADMIN 可登录后台。
     */
    public LoginVO adminLogin(AdminLoginRequest request, String ip, String userAgent) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.getUsername().trim()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            saveLoginLog(user == null ? null : user.getId(), request.getUsername(), ip, userAgent,
                    "ADMIN", false, "用户名或密码错误");
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            saveLoginLog(user.getId(), request.getUsername(), ip, userAgent, "ADMIN", false, "账号已被禁用");
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        boolean isAdmin = roleMapper.selectByUserId(user.getId()).stream()
                .map(SysRole::getCode)
                .anyMatch(code -> "ADMIN".equals(code) || "SUPER_ADMIN".equals(code) || "READONLY".equals(code));
        if (!isAdmin) {
            saveLoginLog(user.getId(), request.getUsername(), ip, userAgent, "ADMIN", false, "无后台权限");
            throw new BusinessException(ResultCode.FORBIDDEN, "该账号没有后台登录权限");
        }
        if (twoFactorService.isEnabled(user)) {
            String challengeToken = twoFactorService.createLoginChallenge(user.getId());
            LoginVO challenge = new LoginVO();
            challenge.setRequire2fa(true);
            challenge.setChallengeToken(challengeToken);
            challenge.setChallengeExpiresIn(300L);
            challenge.setTokenName("Authorization");
            return challenge;
        }
        return issueToken(user, ip, userAgent, "ADMIN");
    }

    /**
     * 管理端两步验证登录：校验一次性挑战与动态码后签发令牌。
     */
    public LoginVO adminLogin2fa(TwoFactorLoginRequest request, String ip, String userAgent) {
        SysUser user = twoFactorService.verifyLoginChallenge(request.getChallengeToken(), request.getCode());
        boolean isAdmin = roleMapper.selectByUserId(user.getId()).stream()
                .map(SysRole::getCode)
                .anyMatch(code -> "ADMIN".equals(code) || "SUPER_ADMIN".equals(code) || "READONLY".equals(code));
        if (!isAdmin) {
            saveLoginLog(user.getId(), user.getUsername(), ip, userAgent, "ADMIN_2FA", false, "无后台权限");
            throw new BusinessException(ResultCode.FORBIDDEN, "该账号没有后台登录权限");
        }
        return issueToken(user, ip, userAgent, "ADMIN_2FA");
    }

    /**
     * 向当前登录挑战对应的管理员邮箱发送两步验证找回验证码。
     */
    public TwoFactorRecoverySendVO sendTwoFactorRecoveryCode(String challengeToken, String ip) {
        return twoFactorService.sendRecoveryCode(challengeToken, ip);
    }

    /**
     * 管理端通过绑定邮箱验证码找回：关闭两步验证并直接登录。
     */
    public LoginVO adminLoginRecover(TwoFactorRecoveryVerifyRequest request, String ip, String userAgent) {
        SysUser user = twoFactorService.recoverLogin(request.getChallengeToken(), request.getCode());
        boolean isAdmin = roleMapper.selectByUserId(user.getId()).stream()
                .map(SysRole::getCode)
                .anyMatch(code -> "ADMIN".equals(code) || "SUPER_ADMIN".equals(code) || "READONLY".equals(code));
        if (!isAdmin) {
            saveLoginLog(user.getId(), user.getUsername(), ip, userAgent,
                    "ADMIN_2FA_RECOVER", false, "无后台权限");
            throw new BusinessException(ResultCode.FORBIDDEN, "该账号没有后台登录权限");
        }
        return issueToken(user, ip, userAgent, "ADMIN_2FA_RECOVER");
    }

    public LoginVO loginByPassword(PasswordLoginRequest request, String ip, String userAgent) {
        String account = request.getAccount() != null && !request.getAccount().isBlank()
                ? request.getAccount().trim()
                : request.getEmail() == null ? "" : request.getEmail().trim();
        if (account.isEmpty()) {
            throw new BusinessException("请输入邮箱或用户名");
        }
        boolean byEmail = account.contains("@");
        LambdaQueryWrapper<SysUser> query = new LambdaQueryWrapper<>();
        if (byEmail) {
            query.eq(SysUser::getEmail, account.toLowerCase());
        } else {
            query.eq(SysUser::getUsername, account);
        }
        SysUser user = userMapper.selectOne(query);
        String loginType = byEmail ? "PASSWORD" : "USERNAME";
        String errorMessage = byEmail ? "邮箱或密码错误" : "用户名或密码错误";
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            saveLoginLog(user == null ? null : user.getId(), account, ip, userAgent,
                    loginType, false, errorMessage);
            if (user != null && user.getPasswordSet() != null && user.getPasswordSet() == 0) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "该账号尚未设置登录密码，请使用邮箱验证码或第三方登录");
            }
            throw new BusinessException(ResultCode.UNAUTHORIZED, errorMessage);
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            saveLoginLog(user.getId(), account, ip, userAgent, loginType, false, "账号已被禁用");
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        return issueToken(user, ip, userAgent, loginType);
    }

    /**
     * 第三方登录成功后的统一令牌签发（登录日志记录 GITHUB / GITEE 等类型）。
     */
    public LoginVO loginByOAuth(SysUser user, String loginType, String ip, String userAgent) {
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        return issueToken(user, ip, userAgent, loginType);
    }

    public LoginVO loginByCode(CodeLoginRequest request, String ip, String userAgent) {
        emailCodeService.verifyCode(request.getEmail(), "LOGIN", request.getCode());
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, request.getEmail().trim().toLowerCase()));
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "该邮箱尚未注册");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            saveLoginLog(user.getId(), request.getEmail(), ip, userAgent, "CODE", false, "账号已被禁用");
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        return issueToken(user, ip, userAgent, "CODE");
    }

    private LoginVO issueToken(SysUser user, String ip, String userAgent, String loginType) {
        StpUtil.login(user.getId());
        String token = StpUtil.getTokenValue();
        loginDeviceService.recordLogin(user.getId(), token, loginType, ip, userAgent);

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);
        user.setLastLoginTime(update.getLastLoginTime());

        saveLoginLog(user.getId(), user.getEmail(), ip, userAgent, loginType, true, "登录成功");
        return new LoginVO(token, "Authorization", buildUserVO(user));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        emailCodeService.verifyCode(request.getEmail(), "RESET", request.getCode());
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, request.getEmail().trim().toLowerCase()));
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "该邮箱尚未注册");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getPassword, passwordEncoder.encode(request.getNewPassword()))
                .set(SysUser::getPasswordSet, 1));
        loginDeviceService.markAllLogout(user.getId());
        StpUtil.logout(user.getId());
    }

    public void changePassword(ChangePasswordRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        if (user.getPasswordSet() != null && user.getPasswordSet() == 0) {
            throw new BusinessException("当前账号尚未设置登录密码，请通过邮箱验证码设置密码");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getPassword, passwordEncoder.encode(request.getNewPassword()))
                .set(SysUser::getPasswordSet, 1));
    }

    /**
     * 通过绑定邮箱验证码设置 / 重设登录密码（适用于第三方登录创建的账号或忘记原密码）。
     */
    public UserVO setPassword(SetPasswordRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            throw new BusinessException("当前账号未绑定邮箱，无法通过验证码设置密码");
        }
        emailCodeService.verifyCode(user.getEmail().trim().toLowerCase(), "PASSWORD", request.getCode());
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getPassword, passwordEncoder.encode(request.getNewPassword()))
                .set(SysUser::getPasswordSet, 1));
        return me();
    }

    public UserVO me() {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        return buildUserVO(user);
    }

    @Transactional
    public UserVO changeEmail(ChangeEmailRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        emailCodeService.verifyCode(request.getNewEmail(), "CHANGE", request.getCode());
        if (userMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, request.getNewEmail().trim().toLowerCase())
                .ne(SysUser::getId, userId))) {
            throw new BusinessException(ResultCode.CONFLICT, "该邮箱已被其他账号使用");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getEmail, request.getNewEmail().trim().toLowerCase()));
        return me();
    }

    /**
     * 提交待审核头像，审核通过前不替换当前头像。
     */
    public UserVO submitAvatar(Long userId, String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank() || avatarUrl.length() > 500) {
            throw new BusinessException("头像地址无效");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getPendingAvatar, avatarUrl)
                .set(SysUser::getAvatarReviewStatus, 1)
                .set(SysUser::getAvatarSubmitTime, LocalDateTime.now()));
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        String displayName = user.getNickname() == null || user.getNickname().isBlank()
                ? user.getUsername() : user.getNickname();
        String noticeContent = "用户「" + displayName + "」提交了新头像，等待审核";
        adminNotificationService.notifyAdmins("AVATAR_REVIEW", "头像待审核", noticeContent,
                "AVATAR", userId, "/users/avatar-reviews");
        adminReviewMailEventPublisher.publish(new AdminReviewMailEvent("AVATAR_REVIEW", "头像待审核",
                noticeContent, "/users/avatar-reviews"));
        return buildUserVO(user);
    }

    /**
     * 修改登录用户名，需通过当前绑定邮箱的验证码校验。
     */
    @Transactional
    public UserVO changeUsername(ChangeUsernameRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户不存在");
        }
        String username = request.getUsername().trim();
        if (username.equalsIgnoreCase(user.getUsername())) {
            throw new BusinessException("新用户名不能与当前用户名相同");
        }
        if (userMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)
                .ne(SysUser::getId, userId))) {
            throw new BusinessException(ResultCode.CONFLICT, "该用户名已被占用");
        }
        emailCodeService.verifyCode(user.getEmail(), "USERNAME", request.getCode());
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getUsername, username));
        return me();
    }

    public UserVO updateProfile(UpdateProfileRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        LambdaUpdateWrapper<SysUser> wrapper = new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, userId);
        if (request.getNickname() != null) {
            wrapper.set(SysUser::getNickname, request.getNickname().trim());
        }
        if (request.getBio() != null) {
            wrapper.set(SysUser::getBio, request.getBio());
        }
        userMapper.update(null, wrapper);
        return me();
    }

    public void logout() {
        Long userId = StpUtil.getLoginIdAsLong();
        loginDeviceService.markLogout(userId, StpUtil.getTokenValue());
        StpUtil.logout();
    }

    /**
     * 注销该账号的全部登录设备。
     */
    public void logoutAll() {
        Long userId = StpUtil.getLoginIdAsLong();
        loginDeviceService.markAllLogout(userId);
        StpUtil.logout(userId);
    }

    /**
     * 当前用户登录过的设备（含已退出 / 已过期记录）。
     */
    public List<LoginDeviceVO> myDevices() {
        Long userId = StpUtil.getLoginIdAsLong();
        return loginDeviceService.listDevices(userId, StpUtil.getTokenValue());
    }

    public PageResult<com.noframe.auth.vo.LoginLogVO> myLoginLogs(long page, long pageSize) {
        Long userId = StpUtil.getLoginIdAsLong();
        Page<SysLoginLog> result = loginLogMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<SysLoginLog>()
                        .eq(SysLoginLog::getUserId, userId)
                        .orderByDesc(SysLoginLog::getCreateTime));
        List<com.noframe.auth.vo.LoginLogVO> records = result.getRecords().stream().map(this::toLoginLogVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    public UserVO buildUserVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPendingAvatar(user.getPendingAvatar());
        vo.setAvatarReviewStatus(user.getAvatarReviewStatus());
        vo.setBio(user.getBio());
        vo.setStatus(user.getStatus());
        vo.setTotpEnabled(twoFactorService.isEnabled(user));
        vo.setPasswordSet(user.getPasswordSet() == null || user.getPasswordSet() == 1);
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setCreateTime(user.getCreateTime());
        vo.setRoles(roleMapper.selectByUserId(user.getId()).stream().map(SysRole::getCode).toList());
        return vo;
    }

    private void saveLoginLog(Long userId, String email, String ip, String userAgent,
                              String loginType, boolean success, String message) {
        SysLoginLog log = new SysLoginLog();
        log.setUserId(userId);
        log.setEmail(email == null ? "" : email);
        log.setIp(ip == null ? "" : ip);
        log.setUserAgent(userAgent == null ? "" : userAgent.substring(0, Math.min(userAgent.length(), 500)));
        log.setLoginType(loginType);
        DeviceUtils.DeviceInfo device = DeviceUtils.parse(log.getUserAgent());
        log.setDeviceType(device.deviceType());
        log.setOsName(device.osName());
        log.setOsVersion(device.osVersion());
        log.setBrowserName(device.browserName());
        log.setSuccess(success ? 1 : 0);
        log.setMessage(message);
        loginLogMapper.insert(log);
    }

    private com.noframe.auth.vo.LoginLogVO toLoginLogVO(SysLoginLog log) {
        com.noframe.auth.vo.LoginLogVO vo = new com.noframe.auth.vo.LoginLogVO();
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
    }
}

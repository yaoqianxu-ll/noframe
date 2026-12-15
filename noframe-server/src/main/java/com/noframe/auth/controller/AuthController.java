package com.noframe.auth.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.noframe.auth.dto.AdminLoginRequest;
import com.noframe.auth.dto.ChangeEmailRequest;
import com.noframe.auth.dto.ChangePasswordRequest;
import com.noframe.auth.dto.ChangeUsernameRequest;
import com.noframe.auth.dto.CodeLoginRequest;
import com.noframe.auth.dto.PasswordLoginRequest;
import com.noframe.auth.dto.RegisterRequest;
import com.noframe.auth.dto.ResetPasswordRequest;
import com.noframe.auth.dto.SendCodeRequest;
import com.noframe.auth.dto.SetPasswordRequest;
import com.noframe.auth.dto.TwoFactorLoginRequest;
import com.noframe.auth.dto.TwoFactorRecoverySendRequest;
import com.noframe.auth.dto.TwoFactorRecoveryVerifyRequest;
import com.noframe.auth.dto.UpdateProfileRequest;
import com.noframe.auth.service.AuthService;
import com.noframe.auth.service.EmailCodeService;
import com.noframe.auth.vo.LoginDeviceVO;
import com.noframe.auth.vo.LoginLogVO;
import com.noframe.auth.vo.LoginVO;
import com.noframe.auth.vo.TwoFactorRecoverySendVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.common.util.IpUtils;
import com.noframe.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 认证接口。
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Validated
@Tag(name = "认证", description = "注册、登录、邮箱验证码与个人账号接口")
public class AuthController {

    private final AuthService authService;
    private final EmailCodeService emailCodeService;

    @PostMapping("/register")
    @RateLimit(key = "auth:register", limit = 5, windowSeconds = 60)
    @Operation(summary = "邮箱注册（注册后自动登录）")
    public Result<LoginVO> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        return Result.ok(authService.register(request, IpUtils.getClientIp(servletRequest), userAgent(servletRequest)));
    }

    @PostMapping("/admin/login")
    @RateLimit(key = "auth:admin-login", limit = 10, windowSeconds = 60)
    @Operation(summary = "管理端用户名密码登录")
    public Result<LoginVO> adminLogin(@Valid @RequestBody AdminLoginRequest request,
                                      HttpServletRequest servletRequest) {
        return Result.ok(authService.adminLogin(request, IpUtils.getClientIp(servletRequest), userAgent(servletRequest)));
    }

    @PostMapping("/admin/login/2fa")
    @RateLimit(key = "auth:admin-2fa", limit = 10, windowSeconds = 60)
    @Operation(summary = "管理端两步验证登录")
    public Result<LoginVO> adminLogin2fa(@Valid @RequestBody TwoFactorLoginRequest request,
                                         HttpServletRequest servletRequest) {
        return Result.ok(authService.adminLogin2fa(request, IpUtils.getClientIp(servletRequest), userAgent(servletRequest)));
    }

    @PostMapping("/admin/2fa/recover/send-code")
    @RateLimit(key = "auth:admin-2fa-recover-send", limit = 3, windowSeconds = 60)
    @Operation(summary = "向管理员绑定邮箱发送两步验证找回验证码")
    public Result<TwoFactorRecoverySendVO> sendTwoFactorRecoveryCode(
            @Valid @RequestBody TwoFactorRecoverySendRequest request,
            HttpServletRequest servletRequest) {
        return Result.ok(authService.sendTwoFactorRecoveryCode(request.getChallengeToken(),
                IpUtils.getClientIp(servletRequest)));
    }

    @PostMapping("/admin/2fa/recover")
    @RateLimit(key = "auth:admin-2fa-recover", limit = 5, windowSeconds = 60)
    @Operation(summary = "通过邮箱验证码重置两步验证并登录")
    public Result<LoginVO> adminLoginRecover(@Valid @RequestBody TwoFactorRecoveryVerifyRequest request,
                                             HttpServletRequest servletRequest) {
        return Result.ok(authService.adminLoginRecover(request,
                IpUtils.getClientIp(servletRequest), userAgent(servletRequest)));
    }

    @PostMapping("/login/password")
    @RateLimit(key = "auth:login-password", limit = 10, windowSeconds = 60)
    @Operation(summary = "邮箱或用户名密码登录")
    public Result<LoginVO> loginByPassword(@Valid @RequestBody PasswordLoginRequest request,
                                           HttpServletRequest servletRequest) {
        return Result.ok(authService.loginByPassword(request, IpUtils.getClientIp(servletRequest), userAgent(servletRequest)));
    }

    @PostMapping("/login/code")
    @RateLimit(key = "auth:login-code", limit = 10, windowSeconds = 60)
    @Operation(summary = "邮箱验证码登录")
    public Result<LoginVO> loginByCode(@Valid @RequestBody CodeLoginRequest request,
                                       HttpServletRequest servletRequest) {
        return Result.ok(authService.loginByCode(request, IpUtils.getClientIp(servletRequest), userAgent(servletRequest)));
    }

    @PostMapping("/email/send-code")
    @RateLimit(key = "auth:send-code", limit = 5, windowSeconds = 60)
    @Operation(summary = "发送邮箱验证码")
    public Result<Void> sendCode(@Valid @RequestBody SendCodeRequest request, HttpServletRequest servletRequest) {
        emailCodeService.sendCode(request.getEmail(), request.getScene(), IpUtils.getClientIp(servletRequest));
        return Result.ok();
    }

    @PostMapping("/password/reset")
    @RateLimit(key = "auth:reset-password", limit = 5, windowSeconds = 60)
    @Operation(summary = "通过邮箱验证码重置密码")
    public Result<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Result.ok();
    }

    @PostMapping("/password/change")
    @SaCheckLogin
    @RateLimit(key = "auth:change-password", limit = 5, windowSeconds = 60, byUser = true)
    @Operation(summary = "修改当前账号密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.ok();
    }

    @PostMapping("/password/set")
    @SaCheckLogin
    @RateLimit(key = "auth:set-password", limit = 5, windowSeconds = 60, byUser = true)
    @Operation(summary = "通过绑定邮箱验证码设置或重设登录密码")
    public Result<UserVO> setPassword(@Valid @RequestBody SetPasswordRequest request) {
        return Result.ok(authService.setPassword(request));
    }

    @PostMapping("/logout")
    @SaCheckLogin
    @Operation(summary = "退出当前登录")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @PostMapping("/logout-all")
    @SaCheckLogin
    @Operation(summary = "退出所有设备")
    public Result<Void> logoutAll() {
        authService.logoutAll();
        return Result.ok();
    }

    @GetMapping("/me")
    @SaCheckLogin
    @Operation(summary = "获取当前登录用户")
    public Result<UserVO> me() {
        return Result.ok(authService.me());
    }

    @PutMapping("/profile")
    @SaCheckLogin
    @Operation(summary = "修改个人资料")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok(authService.updateProfile(request));
    }

    @PostMapping("/email/change")
    @SaCheckLogin
    @RateLimit(key = "auth:change-email", limit = 5, windowSeconds = 60, byUser = true)
    @Operation(summary = "通过邮箱验证码修改绑定邮箱")
    public Result<UserVO> changeEmail(@Valid @RequestBody ChangeEmailRequest request) {
        return Result.ok(authService.changeEmail(request));
    }

    @PostMapping("/username/change")
    @SaCheckLogin
    @RateLimit(key = "auth:change-username", limit = 5, windowSeconds = 60, byUser = true)
    @Operation(summary = "通过邮箱验证码修改登录用户名")
    public Result<UserVO> changeUsername(@Valid @RequestBody ChangeUsernameRequest request) {
        return Result.ok(authService.changeUsername(request));
    }

    @GetMapping("/devices")
    @SaCheckLogin
    @Operation(summary = "我的登录设备")
    public Result<List<LoginDeviceVO>> myDevices() {
        return Result.ok(authService.myDevices());
    }

    @GetMapping("/login-logs")
    @SaCheckLogin
    @Operation(summary = "我的登录日志")
    public Result<PageResult<LoginLogVO>> myLoginLogs(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(authService.myLoginLogs(page, pageSize));
    }

    private String userAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        return ua == null ? "" : ua;
    }
}

package com.noframe.config;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * 只读管理员保护：拥有 READONLY 角色、但不具备 ADMIN / SUPER_ADMIN 角色的账号，
 * 对管理后台接口只能发起 GET / HEAD / OPTIONS 请求，其余请求一律 403。
 */
public class ReadOnlyGuardInterceptor implements HandlerInterceptor {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (SAFE_METHODS.contains(request.getMethod())) {
            return true;
        }
        if (!StpUtil.isLogin()) {
            return true;
        }
        if (StpUtil.hasRole("ADMIN") || StpUtil.hasRole("SUPER_ADMIN")) {
            return true;
        }
        if (StpUtil.hasRole("READONLY")) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只读账号仅可查看，不能修改数据");
        }
        return true;
    }
}

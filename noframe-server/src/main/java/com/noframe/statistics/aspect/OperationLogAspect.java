package com.noframe.statistics.aspect;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.util.IpUtils;
import com.noframe.statistics.entity.SysOperationLog;
import com.noframe.statistics.mapper.SysOperationLogMapper;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理后台写操作审计日志。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final SysOperationLogMapper operationLogMapper;
    private final SysUserMapper userMapper;
    private final ObjectMapper objectMapper;

    @Around("execution(* com.noframe..controller.Admin*.*(..))")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        HttpServletRequest request = currentRequest();
        String httpMethod = request == null ? "" : request.getMethod();
        if (!isWriteMethod(httpMethod)) {
            return joinPoint.proceed();
        }

        Throwable error = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable throwable) {
            error = throwable;
            throw throwable;
        } finally {
            try {
                saveLog(joinPoint, request, error);
            } catch (Exception e) {
                log.warn("操作日志写入失败: {}", e.getMessage());
            }
        }
    }

    private boolean isWriteMethod(String method) {
        return "POST".equals(method) || "PUT".equals(method)
                || "PATCH".equals(method) || "DELETE".equals(method);
    }

    private void saveLog(ProceedingJoinPoint joinPoint, HttpServletRequest request, Throwable error) {
        SysOperationLog logEntry = new SysOperationLog();
        Long userId = null;
        try {
            if (StpUtil.isLogin()) {
                userId = StpUtil.getLoginIdAsLong();
            }
        } catch (Exception ignored) {
            // 未登录时不记录用户
        }
        logEntry.setUserId(userId);
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            logEntry.setUsername(user == null ? "" : user.getNickname());
        } else {
            logEntry.setUsername("");
        }
        String operation = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "#" + joinPoint.getSignature().getName();
        logEntry.setOperation(error == null ? operation : operation + " [失败]");
        logEntry.setMethod(request == null ? "" : request.getMethod());
        logEntry.setPath(request == null ? "" : request.getRequestURI());
        logEntry.setIp(request == null ? "" : IpUtils.getClientIp(request));
        logEntry.setParams(serializeArgs(joinPoint.getArgs()));
        operationLogMapper.insert(logEntry);
    }

    private String serializeArgs(Object[] args) {
        List<Object> values = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            if (arg instanceof ServletRequest || arg instanceof ServletResponse
                    || arg instanceof MultipartFile) {
                continue;
            }
            values.add(arg);
        }
        if (values.isEmpty()) {
            return "";
        }
        try {
            String json = objectMapper.writeValueAsString(values);
            return json.length() > 1000 ? json.substring(0, 1000) : json;
        } catch (Exception e) {
            return "";
        }
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }
}

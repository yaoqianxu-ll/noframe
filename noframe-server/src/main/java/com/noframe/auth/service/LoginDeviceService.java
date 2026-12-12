package com.noframe.auth.service;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.auth.entity.SysLoginDevice;
import com.noframe.auth.mapper.SysLoginDeviceMapper;
import com.noframe.auth.util.DeviceUtils;
import com.noframe.auth.vo.LoginDeviceVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 登录设备服务：持久化设备信息，并基于 Sa-Token 会话计算在线状态与剩余有效期。
 */
@Service
@RequiredArgsConstructor
public class LoginDeviceService {

    private static final int MAX_DEVICES = 100;

    private final SysLoginDeviceMapper deviceMapper;

    @Transactional
    public void recordLogin(Long userId, String token, String loginType, String ip, String userAgent) {
        if (userId == null || token == null || token.isBlank()) {
            return;
        }
        String ua = userAgent == null ? "" : userAgent;
        DeviceUtils.DeviceInfo info = DeviceUtils.parse(ua);
        LocalDateTime now = LocalDateTime.now();
        SysLoginDevice device = new SysLoginDevice();
        device.setUserId(userId);
        device.setTokenHash(hashToken(token));
        device.setLoginType(loginType == null ? "" : loginType);
        device.setIp(ip == null ? "" : ip);
        device.setUserAgent(truncate(ua, 500));
        device.setDeviceType(info.deviceType());
        device.setOsName(info.osName());
        device.setOsVersion(info.osVersion());
        device.setBrowserName(info.browserName());
        device.setLoginTime(now);
        long timeout = StpUtil.getTokenTimeout(token);
        device.setExpiresTime(timeout > 0 ? now.plusSeconds(timeout) : null);
        device.setStatus(1);

        // 同一物理设备（用户 + 设备类型 + 系统 + 浏览器）只保留一行，重复登录时原地更新。
        // 浏览器版本升级不应产生新设备，因此仅按浏览器家族（如 Chrome / Safari）匹配。
        String browserFamily = browserFamily(info.browserName());
        SysLoginDevice existing = deviceMapper.selectList(new LambdaQueryWrapper<SysLoginDevice>()
                        .eq(SysLoginDevice::getUserId, userId)
                        .eq(SysLoginDevice::getDeviceType, info.deviceType())
                        .eq(SysLoginDevice::getOsName, info.osName())
                        .orderByDesc(SysLoginDevice::getLoginTime)
                        .orderByDesc(SysLoginDevice::getId)
                        .last("LIMIT " + MAX_DEVICES))
                .stream()
                .filter(item -> browserFamily(item.getBrowserName()).equals(browserFamily))
                .findFirst()
                .orElse(null);
        if (existing != null) {
            boolean hadLogoutTime = existing.getLogoutTime() != null;
            existing.setTokenHash(device.getTokenHash());
            existing.setLoginType(device.getLoginType());
            existing.setIp(device.getIp());
            existing.setUserAgent(device.getUserAgent());
            existing.setOsVersion(device.getOsVersion());
            existing.setBrowserName(info.browserName());
            existing.setLoginTime(device.getLoginTime());
            existing.setExpiresTime(device.getExpiresTime());
            existing.setStatus(1);
            existing.setLogoutTime(null);
            deviceMapper.updateById(existing);
            if (hadLogoutTime) {
                // MyBatis-Plus 默认忽略 null 字段，退出时间需显式清空
                deviceMapper.update(null, new LambdaUpdateWrapper<SysLoginDevice>()
                        .eq(SysLoginDevice::getId, existing.getId())
                        .set(SysLoginDevice::getLogoutTime, null));
            }
        } else {
            deviceMapper.insert(device);
        }
    }

    public List<LoginDeviceVO> listDevices(Long userId, String currentToken) {
        List<SysLoginDevice> devices = deviceMapper.selectList(new LambdaQueryWrapper<SysLoginDevice>()
                .eq(SysLoginDevice::getUserId, userId)
                .orderByDesc(SysLoginDevice::getLoginTime)
                .last("LIMIT " + MAX_DEVICES));
        Map<String, String> liveTokens = liveTokens(userId);
        String currentHash = currentToken == null || currentToken.isBlank() ? "" : hashToken(currentToken);
        boolean activeTimeoutEnabled = SaManager.getConfig().getActiveTimeout() > 0;

        List<Long> offlineIds = new ArrayList<>();
        List<LoginDeviceVO> result = new ArrayList<>();
        for (SysLoginDevice device : devices) {
            String liveToken = liveTokens.get(device.getTokenHash());
            boolean online = false;
            long expiresIn = -1;
            if (liveToken != null) {
                try {
                    long tokenTimeout = StpUtil.getTokenTimeout(liveToken);
                    if (tokenTimeout > 0) {
                        if (activeTimeoutEnabled) {
                            long activeTimeout = StpUtil.getStpLogic().getTokenActiveTimeoutByToken(liveToken);
                            if (activeTimeout > 0) {
                                online = true;
                                expiresIn = Math.min(tokenTimeout, activeTimeout);
                            }
                        } else {
                            online = true;
                            expiresIn = tokenTimeout;
                        }
                    }
                } catch (Exception ignored) {
                    online = false;
                }
            }
            if (!online && Objects.equals(device.getStatus(), 1)) {
                offlineIds.add(device.getId());
            }
            LoginDeviceVO vo = new LoginDeviceVO();
            vo.setId(device.getId());
            vo.setDeviceType(device.getDeviceType());
            vo.setOsName(device.getOsName());
            vo.setOsVersion(device.getOsVersion());
            vo.setBrowserName(device.getBrowserName());
            vo.setIp(device.getIp());
            vo.setLoginType(device.getLoginType());
            vo.setLoginTime(device.getLoginTime());
            vo.setLogoutTime(device.getLogoutTime());
            vo.setExpiresInSeconds(online ? expiresIn : -1);
            vo.setOnline(online);
            vo.setCurrent(device.getTokenHash().equals(currentHash));
            result.add(vo);
        }
        if (!offlineIds.isEmpty()) {
            deviceMapper.update(null, new LambdaUpdateWrapper<SysLoginDevice>()
                    .in(SysLoginDevice::getId, offlineIds)
                    .eq(SysLoginDevice::getStatus, 1)
                    .set(SysLoginDevice::getStatus, 0)
                    .set(SysLoginDevice::getLogoutTime, LocalDateTime.now()));
        }
        return result;
    }

    public void markLogout(Long userId, String token) {
        if (userId == null || token == null || token.isBlank()) {
            return;
        }
        deviceMapper.update(null, new LambdaUpdateWrapper<SysLoginDevice>()
                .eq(SysLoginDevice::getUserId, userId)
                .eq(SysLoginDevice::getTokenHash, hashToken(token))
                .eq(SysLoginDevice::getStatus, 1)
                .set(SysLoginDevice::getStatus, 0)
                .set(SysLoginDevice::getLogoutTime, LocalDateTime.now()));
    }

    public void markAllLogout(Long userId) {
        if (userId == null) {
            return;
        }
        deviceMapper.update(null, new LambdaUpdateWrapper<SysLoginDevice>()
                .eq(SysLoginDevice::getUserId, userId)
                .eq(SysLoginDevice::getStatus, 1)
                .set(SysLoginDevice::getStatus, 0)
                .set(SysLoginDevice::getLogoutTime, LocalDateTime.now()));
    }

    private Map<String, String> liveTokens(Long userId) {
        Map<String, String> result = new HashMap<>();
        try {
            List<String> tokens = StpUtil.getTokenValueListByLoginId(userId);
            if (tokens != null) {
                for (String token : tokens) {
                    if (token != null && !token.isBlank()) {
                        result.put(hashToken(token), token);
                    }
                }
            }
        } catch (Exception ignored) {
            // 会话存储异常时按离线处理
        }
        return result;
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Token 哈希计算失败", e);
        }
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    /**
     * 浏览器家族：去掉版本号，例如 "Chrome 158.0.0.0" -> "Chrome"。
     */
    private String browserFamily(String browserName) {
        if (browserName == null || browserName.isBlank()) {
            return "";
        }
        int space = browserName.indexOf(' ');
        return space < 0 ? browserName : browserName.substring(0, space);
    }
}

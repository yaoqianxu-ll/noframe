package com.noframe.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.auth.entity.SysLoginLog;
import com.noframe.auth.mapper.SysLoginLogMapper;
import com.noframe.common.service.IpLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户 IP 属地解析：优先取最近一次公网登录 IP 的省份，并做短时缓存。
 */
@Service
@RequiredArgsConstructor
public class UserLocationService {

    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;
    private static final int LOG_LIMIT = 20;
    private static final int CACHE_LIMIT = 2000;

    private final SysLoginLogMapper loginLogMapper;
    private final IpLocationService ipLocationService;
    private final Map<Long, CacheEntry> cache = new ConcurrentHashMap<>();

    public String resolve(Long userId) {
        if (userId == null) {
            return null;
        }
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(userId);
        if (cached != null && cached.expireAt() > now) {
            return cached.location();
        }
        String location = doResolve(userId);
        if (cache.size() > CACHE_LIMIT) {
            cache.clear();
        }
        cache.put(userId, new CacheEntry(location, now + CACHE_TTL_MS));
        return location;
    }

    private String doResolve(Long userId) {
        List<SysLoginLog> loginLogs = loginLogMapper.selectList(new LambdaQueryWrapper<SysLoginLog>()
                .eq(SysLoginLog::getUserId, userId)
                .eq(SysLoginLog::getSuccess, 1)
                .orderByDesc(SysLoginLog::getId)
                .last("LIMIT " + LOG_LIMIT));
        for (SysLoginLog loginLog : loginLogs) {
            String resolved = ipLocationService.lookupProvince(loginLog.getIp());
            if (resolved != null && !"本地".equals(resolved)) {
                return resolved;
            }
        }
        if (!loginLogs.isEmpty()) {
            return ipLocationService.lookupProvince(loginLogs.get(0).getIp());
        }
        return null;
    }

    private record CacheEntry(String location, long expireAt) {
    }
}

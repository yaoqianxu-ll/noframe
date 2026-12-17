package com.noframe.statistics.service;

import com.noframe.common.constant.RedisKeys;
import com.noframe.statistics.dto.VisitRequest;
import com.noframe.statistics.entity.BlogVisitLog;
import com.noframe.statistics.mapper.BlogVisitLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 访问统计服务（Redis 去重，避免刷新刷量）。
 */
@Service
@RequiredArgsConstructor
public class VisitService {

    private final BlogVisitLogMapper visitLogMapper;
    private final StringRedisTemplate redisTemplate;

    public void record(VisitRequest request, String ip, String userAgent, String referer, Long userId) {
        String dedupeKey = RedisKeys.visitDedupe(ip, request.getPath());
        Boolean first = redisTemplate.opsForValue().setIfAbsent(dedupeKey, "1", Duration.ofSeconds(60));
        if (Boolean.FALSE.equals(first)) {
            return;
        }
        BlogVisitLog log = new BlogVisitLog();
        log.setPath(truncate(request.getPath(), 255));
        log.setPageType(request.getPageType());
        log.setArticleId(request.getArticleId());
        log.setUserId(userId);
        log.setIp(truncate(ip, 64));
        log.setUserAgent(truncate(userAgent, 500));
        log.setReferer(truncate(referer, 500));
        visitLogMapper.insert(log);
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}

package com.noframe.presence.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.presence.dto.PresenceHeartbeatRequest;
import com.noframe.presence.vo.PresenceSummaryVO;
import com.noframe.presence.vo.PresenceSummaryVO.ReadingVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 此刻在线服务：基于 Redis Hash 聚合访客在线状态与「正在读」的文章。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PresenceService {

    /** 在线访客活跃表：field = visitorId，value = JSON {path,title,ts} */
    private static final String ACTIVE_KEY = "noframe:presence:active";

    /** 超过该时长未心跳视为离线（毫秒） */
    private static final long OFFLINE_MS = 75_000L;

    /** 「正在读」最多返回条数 */
    private static final int MAX_READING = 5;

    /** 文章详情路径前缀 */
    private static final String JOURNAL_PREFIX = "/journal/";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 记录一次心跳：覆盖写入访客当前页面信息。
     */
    public void heartbeat(PresenceHeartbeatRequest request) {
        if (request == null || !StringUtils.hasText(request.getVisitorId())) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("path", request.getPath() == null ? "" : request.getPath());
        payload.put("title", request.getTitle() == null ? "" : request.getTitle());
        payload.put("ts", System.currentTimeMillis());
        try {
            String json = objectMapper.writeValueAsString(payload);
            redisTemplate.opsForHash().put(ACTIVE_KEY, request.getVisitorId(), json);
        } catch (Exception e) {
            log.warn("写入在线心跳失败: {}", e.getMessage());
        }
    }

    /**
     * 聚合在线摘要：清理超时离线条目，统计在线人数与「正在读」文章。
     */
    public PresenceSummaryVO summary() {
        PresenceSummaryVO summary = new PresenceSummaryVO();
        summary.setOnline(0);
        summary.setReading(new ArrayList<>());

        Map<Object, Object> entries;
        try {
            entries = redisTemplate.opsForHash().entries(ACTIVE_KEY);
        } catch (RuntimeException e) {
            log.warn("读取在线摘要失败: {}", e.getMessage());
            return summary;
        }
        if (entries == null || entries.isEmpty()) {
            return summary;
        }

        long now = System.currentTimeMillis();
        List<Object> staleFields = new ArrayList<>();
        Map<String, ReadingVO> readingByTitle = new LinkedHashMap<>();
        int online = 0;

        for (Map.Entry<Object, Object> entry : entries.entrySet()) {
            JsonNode node;
            try {
                node = objectMapper.readTree(String.valueOf(entry.getValue()));
            } catch (Exception e) {
                // 单条损坏，忽略
                continue;
            }
            long ts = node.path("ts").asLong(0L);
            if (now - ts > OFFLINE_MS) {
                staleFields.add(entry.getKey());
                continue;
            }
            online++;

            String path = node.path("path").asText("");
            String title = node.path("title").asText("");
            if (path.startsWith(JOURNAL_PREFIX) && StringUtils.hasText(title)) {
                ReadingVO reading = readingByTitle.get(title);
                if (reading == null) {
                    readingByTitle.put(title, new ReadingVO(title, path, 1));
                } else {
                    reading.setCount(reading.getCount() + 1);
                }
            }
        }

        if (!staleFields.isEmpty()) {
            try {
                redisTemplate.opsForHash().delete(ACTIVE_KEY, staleFields.toArray());
            } catch (RuntimeException e) {
                log.warn("清理离线在线记录失败: {}", e.getMessage());
            }
        }

        List<ReadingVO> reading = readingByTitle.values().stream()
                .sorted(Comparator.comparingInt(ReadingVO::getCount).reversed())
                .limit(MAX_READING)
                .toList();

        summary.setOnline(online);
        summary.setReading(reading);
        return summary;
    }
}

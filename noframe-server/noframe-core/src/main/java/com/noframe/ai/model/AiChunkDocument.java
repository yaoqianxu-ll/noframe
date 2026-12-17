package com.noframe.ai.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 写入 ES 的语义索引片段。
 */
public record AiChunkDocument(
        String chunkId,
        String contentType,
        Long bizId,
        String title,
        String slug,
        String heading,
        String content,
        String url,
        String publishTime,
        Long viewCount,
        List<Float> embedding
) {

    public Map<String, Object> source() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("chunkId", chunkId);
        source.put("contentType", contentType);
        source.put("bizId", bizId);
        source.put("title", title);
        source.put("slug", slug);
        source.put("heading", heading);
        source.put("content", content);
        source.put("url", url);
        source.put("publishTime", publishTime);
        source.put("viewCount", viewCount);
        source.put("embedding", embedding);
        return source;
    }
}

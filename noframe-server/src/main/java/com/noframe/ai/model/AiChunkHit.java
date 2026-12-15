package com.noframe.ai.model;

/**
 * 从 Elasticsearch 检索到的语义片段。
 */
public record AiChunkHit(
        String chunkId,
        String contentType,
        Long bizId,
        String title,
        String slug,
        String heading,
        String content,
        String url,
        Long viewCount,
        double score
) {
}

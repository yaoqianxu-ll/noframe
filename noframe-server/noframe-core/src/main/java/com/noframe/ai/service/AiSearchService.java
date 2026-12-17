package com.noframe.ai.service;

import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.model.AiChunkHit;
import com.noframe.ai.vo.AiSearchResultVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.search.util.SearchTextUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 语义检索：向量召回 + BM25 召回，使用 RRF 融合。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiSearchService {

    private static final int RRF_K = 60;
    private static final int SNIPPET_LENGTH = 240;

    private final AiConfigService configService;
    private final AiClient aiClient;
    private final AiEsClient esClient;

    public List<AiSearchResultVO> search(String query, String type, Integer limit) {
        AiSettings settings = configService.settings();
        if (!settings.searchReady()) {
            throw new BusinessException("语义检索尚未启用，请先在系统配置中完成 AI 设置");
        }
        int size = limit == null ? settings.topK() : Math.max(1, Math.min(10, limit));
        List<AiChunkHit> hits = retrieve(query, type, size, settings);
        return toResults(hits, query);
    }

    public List<AiChunkHit> retrieveForChat(String question, AiSettings settings) {
        return retrieve(question, null, settings.topK(), settings);
    }

    private List<AiChunkHit> retrieve(String query, String type, int size, AiSettings settings) {
        String clean = query == null ? "" : query.trim();
        if (clean.isEmpty()) {
            return List.of();
        }
        List<AiChunkHit> vectorHits = List.of();
        try {
            List<Float> vector = toList(aiClient.embed(List.of(clean), settings).get(0));
            vectorHits = esClient.searchVector(AiEsClient.INDEX_NAME, vector, size * 2, type, settings.minScore());
        } catch (BusinessException e) {
            log.warn("向量召回失败，降级为关键词召回: {}", e.getMessage());
        }
        List<AiChunkHit> keywordHits = esClient.searchKeyword(AiEsClient.INDEX_NAME, clean, size * 2, type);
        return merge(vectorHits, keywordHits, size);
    }

    public List<AiSearchResultVO> toResults(List<AiChunkHit> hits, String query) {
        List<AiSearchResultVO> results = new ArrayList<>();
        for (AiChunkHit hit : hits) {
            AiSearchResultVO vo = new AiSearchResultVO();
            vo.setChunkId(hit.chunkId());
            vo.setType(hit.contentType());
            vo.setId(hit.bizId());
            vo.setTitle(hit.title());
            vo.setSlug(hit.slug());
            vo.setHeading(hit.heading());
            vo.setSnippet(SearchTextUtils.snippet(hit.content(), query, SNIPPET_LENGTH));
            vo.setUrl(hit.url());
            vo.setViewCount(hit.viewCount());
            results.add(vo);
        }
        return results;
    }

    private List<AiChunkHit> merge(List<AiChunkHit> vectorHits, List<AiChunkHit> keywordHits, int size) {
        Map<String, RankedHit> merged = new LinkedHashMap<>();
        for (int i = 0; i < vectorHits.size(); i++) {
            RankedHit ranked = new RankedHit(vectorHits.get(i), 1.0 / (RRF_K + i + 1));
            merged.merge(vectorHits.get(i).chunkId(), ranked, RankedHit::plus);
        }
        for (int i = 0; i < keywordHits.size(); i++) {
            RankedHit ranked = new RankedHit(keywordHits.get(i), 1.0 / (RRF_K + i + 1));
            merged.merge(keywordHits.get(i).chunkId(), ranked, RankedHit::plus);
        }
        return merged.values().stream()
                .sorted((left, right) -> Double.compare(right.score(), left.score()))
                .limit(size)
                .map(RankedHit::hit)
                .toList();
    }

    private List<Float> toList(float[] vector) {
        List<Float> values = new ArrayList<>(vector.length);
        for (float value : vector) {
            values.add(value);
        }
        return values;
    }

    private record RankedHit(AiChunkHit hit, double score) {
        private RankedHit plus(RankedHit other) {
            return new RankedHit(hit, score + other.score);
        }
    }
}

package com.noframe.ai.config;

import org.springframework.util.StringUtils;

/**
 * AI 语义检索 / RAG 配置快照。
 */
public record AiSettings(
        boolean enabled,
        String baseUrl,
        String apiKey,
        String embeddingModel,
        int embeddingDim,
        String chatBaseUrl,
        String chatApiKey,
        String chatModel,
        int topK,
        double minScore,
        String systemPrompt,
        String personaName,
        String personaTitle,
        String personaAvatar,
        String personaDescription,
        String personaTone,
        String personaBoundaries,
        String personalCorpus,
        boolean memoryEnabled,
        int memoryMaxItems
) {

    public boolean searchReady() {
        return enabled && StringUtils.hasText(baseUrl)
                && StringUtils.hasText(embeddingModel) && embeddingDim > 0;
    }

    public boolean chatReady() {
        return searchReady() && StringUtils.hasText(chatModel)
                && StringUtils.hasText(effectiveChatBaseUrl());
    }

    public String effectiveChatBaseUrl() {
        return StringUtils.hasText(chatBaseUrl) ? chatBaseUrl.trim() : baseUrl;
    }

    public String effectiveChatApiKey() {
        return StringUtils.hasText(chatApiKey) ? chatApiKey : apiKey;
    }
}

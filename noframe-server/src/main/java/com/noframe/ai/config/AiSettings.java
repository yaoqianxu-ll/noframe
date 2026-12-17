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
        String reasoningModel,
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

    /** Agent 只需要 Chat 模型，不依赖 Embedding 与向量检索。 */
    public boolean agentReady() {
        return enabled && StringUtils.hasText(chatModel)
                && StringUtils.hasText(effectiveChatBaseUrl());
    }

    public String effectiveChatBaseUrl() {
        return StringUtils.hasText(chatBaseUrl) ? chatBaseUrl.trim() : baseUrl;
    }

    public String effectiveChatApiKey() {
        return StringUtils.hasText(chatApiKey) ? chatApiKey : apiKey;
    }

    /** 深度思考模型；未单独配置时复用普通 Chat 模型。 */
    public String effectiveReasoningModel() {
        return StringUtils.hasText(reasoningModel) ? reasoningModel.trim() : chatModel;
    }
}

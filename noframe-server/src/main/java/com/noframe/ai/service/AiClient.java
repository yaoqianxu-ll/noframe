package com.noframe.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.config.AiSettings;
import com.noframe.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * OpenAI 兼容的 Embedding / Chat 客户端。
 * 密钥只从服务端管理配置读取，不会出现在前端。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();

    public List<float[]> embed(List<String> texts, AiSettings settings) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", settings.embeddingModel());
        body.put("input", texts);
        JsonNode root = postJson(join(settings.baseUrl(), "/embeddings"), settings.apiKey(), body);
        JsonNode data = root.path("data");
        if (!data.isArray() || data.size() != texts.size()) {
            throw new BusinessException("Embedding 服务返回的数据数量不匹配");
        }
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (int i = 0; i < data.size(); i++) {
            JsonNode embedding = data.get(i).path("embedding");
            if (!embedding.isArray() || embedding.isEmpty()) {
                throw new BusinessException("Embedding 服务返回了空向量");
            }
            if (embedding.size() != settings.embeddingDim()) {
                throw new BusinessException("Embedding 维度与系统配置不一致：模型返回 "
                        + embedding.size() + " 维，配置为 " + settings.embeddingDim() + " 维");
            }
            float[] vector = new float[embedding.size()];
            for (int j = 0; j < embedding.size(); j++) {
                vector[j] = (float) embedding.get(j).asDouble();
            }
            vectors.add(vector);
        }
        return vectors;
    }

    /**
     * 流式调用 Chat Completions，逐段回调增量文本。
     * onReasoning 在收到第一个 reasoning_content 片段时触发一次（只作进度提示，不暴露推理原文）。
     */
    public void streamChat(AiSettings settings, String model, int maxTokens,
                           List<Map<String, String>> messages,
                           Consumer<String> onToken, Runnable onReasoning) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", 0.2);
        body.put("max_tokens", maxTokens > 0 ? maxTokens : 4096);
        body.put("stream", true);

        HttpRequest request = requestBuilder(join(settings.effectiveChatBaseUrl(), "/chat/completions"),
                settings.effectiveChatApiKey())
                .header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(writeJson(body), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream stream = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    String detail = readError(stream);
                    throw new BusinessException("AI 服务调用失败（HTTP " + response.statusCode() + "）" + detail);
                }
                boolean[] emittedContent = {false};
                String[] finishReason = {""};
                int[] reasoningChunks = {0};
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data:")) {
                            continue;
                        }
                        String payload = line.substring(5).trim();
                        if (payload.isEmpty()) {
                            continue;
                        }
                        if ("[DONE]".equals(payload)) {
                            break;
                        }
                        JsonNode node = objectMapper.readTree(payload);
                        JsonNode choice = node.path("choices").path(0);
                        JsonNode delta = choice.path("delta");
                        String reasoning = delta.path("reasoning_content").asText("");
                        if (!reasoning.isEmpty()) {
                            reasoningChunks[0]++;
                            if (reasoningChunks[0] == 1 && onReasoning != null) {
                                onReasoning.run();
                            }
                        }
                        String token = delta.path("content").asText("");
                        if (!token.isEmpty()) {
                            emittedContent[0] = true;
                            onToken.accept(token);
                        }
                        String reason = choice.path("finish_reason").asText("");
                        if (!reason.isEmpty()) {
                            finishReason[0] = reason;
                        }
                    }
                }
                if (!emittedContent[0]) {
                    if ("length".equals(finishReason[0])) {
                        log.warn("AI Chat returned no content because the token limit was exhausted, reasoningChunks={}",
                                reasoningChunks[0]);
                        throw new BusinessException("AI 思考过长，未生成最终回答，请重试或缩小问题范围");
                    }
                    log.warn("AI Chat returned an empty answer, finishReason={}, reasoningChunks={}",
                            finishReason[0], reasoningChunks[0]);
                    throw new BusinessException("AI 未返回有效回答，请重试");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("AI 回答被中断");
        } catch (IOException e) {
            log.warn("AI Chat 调用失败: {}", e.getMessage());
            throw new BusinessException("AI 服务连接失败，请稍后重试");
        }
    }

    /**
     * 非流式 Chat Completions，支持 OpenAI 兼容的 function / tool calling。
     * Agent 需要等待完整工具调用后再执行，因此不复用流式接口。
     */
    public ToolChatResult chatWithTools(AiSettings settings, String model, int maxTokens,
                                        List<Map<String, Object>> messages,
                                        List<Map<String, Object>> tools) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("temperature", 0.3);
        body.put("max_tokens", maxTokens > 0 ? maxTokens : 4096);
        body.put("stream", false);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }
        JsonNode root = postJson(join(settings.effectiveChatBaseUrl(), "/chat/completions"),
                settings.effectiveChatApiKey(), body);
        JsonNode choice = root.path("choices").path(0);
        JsonNode message = choice.path("message");
        String content = message.path("content").asText("");
        List<ToolCall> calls = new ArrayList<>();
        JsonNode toolCalls = message.path("tool_calls");
        if (toolCalls.isArray()) {
            for (JsonNode toolCall : toolCalls) {
                String id = toolCall.path("id").asText("");
                JsonNode function = toolCall.path("function");
                String name = function.path("name").asText("");
                String arguments = function.path("arguments").asText("");
                if (!name.isEmpty()) {
                    calls.add(new ToolCall(id, name, arguments));
                }
            }
        }
        String finishReason = choice.path("finish_reason").asText("");
        if (!StringUtils.hasText(content) && calls.isEmpty()) {
            log.warn("AI tool chat returned an empty message, finishReason={}", finishReason);
            throw new BusinessException("AI 未返回有效内容，请稍后重试");
        }
        return new ToolChatResult(content, calls, finishReason);
    }

    /** 一次工具调用。arguments 是模型生成的 JSON 字符串，调用方必须校验。 */
    public record ToolCall(String id, String name, String arguments) {
    }

    public record ToolChatResult(String content, List<ToolCall> toolCalls, String finishReason) {
    }

    private JsonNode postJson(String url, String apiKey, Object body) {
        HttpRequest request = requestBuilder(url, apiKey)
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(writeJson(body), StandardCharsets.UTF_8))
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream stream = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    String detail = readError(stream);
                    throw new BusinessException("AI 服务调用失败（HTTP " + response.statusCode() + "）" + detail);
                }
                return objectMapper.readTree(stream);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException("AI 服务调用被中断");
        } catch (IOException e) {
            log.warn("AI 接口调用失败: {}", e.getMessage());
            throw new BusinessException("AI 服务连接失败，请稍后重试");
        }
    }

    private HttpRequest.Builder requestBuilder(String url, String apiKey) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json");
        if (StringUtils.hasText(apiKey)) {
            builder.header("Authorization", "Bearer " + apiKey.trim());
        }
        return builder;
    }

    private String writeJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new BusinessException("AI 请求参数序列化失败");
        }
    }

    private String readError(InputStream stream) {
        try {
            byte[] bytes = stream.readNBytes(2048);
            String text = new String(bytes, StandardCharsets.UTF_8);
            JsonNode root = objectMapper.readTree(text);
            String message = root.path("error").path("message").asText("");
            if (!StringUtils.hasText(message)) {
                message = root.path("message").asText("");
            }
            if (StringUtils.hasText(message)) {
                return "：" + (message.length() > 180 ? message.substring(0, 180) : message);
            }
        } catch (Exception ignored) {
            // 错误体不是 JSON 时使用通用提示
        }
        return "";
    }

    private String join(String baseUrl, String path) {
        if (!StringUtils.hasText(baseUrl)) {
            throw new BusinessException("请先在系统配置中填写 AI Base URL");
        }
        String value = baseUrl.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value + path;
    }
}

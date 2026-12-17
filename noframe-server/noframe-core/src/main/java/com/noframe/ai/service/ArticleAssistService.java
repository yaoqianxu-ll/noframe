package com.noframe.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.dto.ArticleAssistRequest;
import com.noframe.ai.vo.ArticleAssistVO;
import com.noframe.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 文章 AI 写作辅助：根据标题与正文生成摘要、SEO 描述、SEO 关键词与标签建议。
 *
 * <p>复用 AiClient 的非流式 Chat 能力，要求模型输出严格 JSON 后由后端做容错解析与长度兜底。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleAssistService {

    private static final int MAX_TOKENS = 1024;
    private static final int CONTENT_LIMIT = 6000;
    private static final int TAG_LIMIT = 20;
    private static final int TAG_MAX_COUNT = 8;
    private static final int SUMMARY_LIMIT = 300;
    private static final int SEO_DESCRIPTION_LIMIT = 500;
    private static final int SEO_KEYWORDS_LIMIT = 255;

    private static final String SYSTEM_PROMPT = """
            你是中文技术博客编辑助手。请根据用户提供的文章标题和正文，生成摘要、SEO 描述、SEO 关键词和标签建议。
            要求：
            1. 只输出严格的 JSON，不要输出任何解释文字，也不要使用 Markdown 代码块包裹。
            2. 输出格式为：{"summary":"...","seoDescription":"...","seoKeywords":"...","tags":["..."]}
            3. summary 为 60-150 字的中文摘要，概括文章核心内容。
            4. seoDescription 为 80-160 字的 SEO 描述，突出文章价值与关键词。
            5. seoKeywords 为 3-6 个英文逗号分隔的关键词。
            6. tags 为 3-6 个简短的中文或英文标签，单个标签不超过 20 个字。
            """;

    private final AiConfigService aiConfigService;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    /**
     * 生成文章摘要、SEO 描述、SEO 关键词与标签建议。
     */
    public ArticleAssistVO assist(ArticleAssistRequest request) {
        AiSettings settings = aiConfigService.settings();
        if (!settings.agentReady()) {
            throw new BusinessException("AI 服务未启用或未配置 Chat 模型");
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(message("system", SYSTEM_PROMPT));
        messages.add(message("user", buildUserPrompt(request)));

        AiClient.ToolChatResult result = aiClient.chatWithTools(
                settings, settings.chatModel(), MAX_TOKENS, messages, List.of());

        return parseResult(result.content());
    }

    /** 拼接标题与正文，正文截断到最多 6000 字符，避免提示词过长。 */
    private String buildUserPrompt(ArticleAssistRequest request) {
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.length() > CONTENT_LIMIT) {
            content = content.substring(0, CONTENT_LIMIT);
        }
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        return "标题：" + title + "\n\n正文：" + content;
    }

    /** 解析模型返回的 JSON 文本，容错处理并用空值兜底。 */
    private ArticleAssistVO parseResult(String content) {
        String raw = StringUtils.hasText(content) ? content.trim() : "";
        if (!StringUtils.hasText(raw)) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }

        String json = extractJson(raw);
        JsonNode root;
        try {
            root = objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("AI 文章辅助返回内容解析失败: {}", e.getMessage());
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }
        if (root == null || !root.isObject()) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }

        ArticleAssistVO vo = new ArticleAssistVO();
        vo.setSummary(clamp(text(root, "summary"), SUMMARY_LIMIT));
        vo.setSeoDescription(clamp(text(root, "seoDescription"), SEO_DESCRIPTION_LIMIT));
        vo.setSeoKeywords(clamp(text(root, "seoKeywords"), SEO_KEYWORDS_LIMIT));
        vo.setTags(parseTags(root.path("tags")));
        return vo;
    }

    /** 去掉可能的 Markdown 代码块包裹，截取第一个 '{' 到最后一个 '}' 之间的 JSON 子串。 */
    private String extractJson(String raw) {
        String text = raw.trim();
        if (text.startsWith("```")) {
            int firstLineEnd = text.indexOf('\n');
            if (firstLineEnd > 0) {
                text = text.substring(firstLineEnd + 1);
            }
            int fenceEnd = text.lastIndexOf("```");
            if (fenceEnd >= 0) {
                text = text.substring(0, fenceEnd);
            }
            text = text.trim();
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }

    /** 读取字段文本，缺失时返回空串。 */
    private String text(JsonNode root, String field) {
        JsonNode node = root.path(field);
        if (node.isMissingNode() || node.isNull()) {
            return "";
        }
        return node.asText("").trim();
    }

    /** 标签需为数组：逐项 trim、去重、过滤空、最多 8 个、单项截断 20 字。 */
    private List<String> parseTags(JsonNode tagsNode) {
        if (tagsNode == null || !tagsNode.isArray()) {
            return new ArrayList<>();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (JsonNode item : tagsNode) {
            String tag = item == null ? "" : item.asText("").trim();
            if (!StringUtils.hasText(tag)) {
                continue;
            }
            if (tag.length() > TAG_LIMIT) {
                tag = tag.substring(0, TAG_LIMIT);
            }
            unique.add(tag);
            if (unique.size() >= TAG_MAX_COUNT) {
                break;
            }
        }
        return new ArrayList<>(unique);
    }

    private Map<String, Object> message(String role, String content) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private String clamp(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}

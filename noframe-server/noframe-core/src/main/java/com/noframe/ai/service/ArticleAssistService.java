package com.noframe.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.dto.ArticleAssistRequest;
import com.noframe.ai.dto.ArticleReviewRequest;
import com.noframe.ai.vo.ArticleAssistVO;
import com.noframe.ai.vo.ArticleReviewVO;
import com.noframe.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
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

    /** 文章级 AI 审稿：输出更长，使用独立的 token 预算。 */
    private static final int REVIEW_MAX_TOKENS = 2000;
    private static final int REVIEW_SUMMARY_LIMIT = 500;
    private static final int REVIEW_QUOTE_LIMIT = 200;
    private static final int REVIEW_MESSAGE_LIMIT = 300;
    private static final int REVIEW_SUGGESTION_LIMIT = 300;
    private static final int REVIEW_MAX_ISSUES = 20;
    /** 模型漏返回分值时的中性默认值（不因缺字段直接给出 0 分误导用户）。 */
    private static final int REVIEW_DEFAULT_SCORE = 60;
    private static final int SCORE_MAX = 100;
    private static final Set<String> REVIEW_ISSUE_TYPES = Set.of("TYPO", "TITLE", "SEO", "READABILITY");
    private static final Set<String> REVIEW_SEVERITIES = Set.of("HIGH", "MEDIUM", "LOW");
    private static final String REVIEW_DEFAULT_ISSUE_TYPE = "READABILITY";
    private static final String REVIEW_DEFAULT_SEVERITY = "LOW";

    private static final String REVIEW_SYSTEM_PROMPT = """
            你是中文技术博客的资深审稿编辑。请对用户提供的文章做发布前审查，覆盖四个维度：
            1. 错别字（typos）：错别字、别字、标点误用、明显的表述笔误。
            2. 标题（title）：标题吸引力、准确性与正文内容是否一致。
            3. SEO（seo）：标题 / 描述中的关键词覆盖度，以及摘要、SEO 标题、SEO 描述是否具备检索价值。
            4. 可读性（readability）：句子长度、段落结构、专业术语是否有必要解释。
            要求：
            1. 只输出严格的 JSON，不要输出任何解释文字，也不要使用 Markdown 代码块包裹。
            2. 输出格式为：{"score":86,"dimensions":{"title":80,"seo":75,"readability":90,"typos":95},"issues":[{"type":"TYPO","severity":"HIGH","quote":"原文片段","message":"问题说明","suggestion":"修改建议"}],"summary":"整体评价"}
            3. score 与 dimensions 的每一项都是 0-100 的整数；dimensions 必须包含 title、seo、readability、typos 四个字段。
            4. issues 最多 20 条，按严重程度从高到低排序（HIGH 在前）。
            5. issues[].type 只能是 TYPO、TITLE、SEO、READABILITY；issues[].severity 只能是 HIGH、MEDIUM、LOW。
            6. issues[].quote 必须引用原文中的片段（可截断），issues[].message 说明问题，issues[].suggestion 给出可直接采用的修改建议。
            7. summary 为不超过 500 字的中文整体评价，指出最主要的改进点。
            8. 全部内容使用中文回答。
            """;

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

    /**
     * 文章级 AI 审稿：从错别字、标题、SEO、可读性四个维度给出分数与修改建议。
     *
     * <p>与 {@link #assist(ArticleAssistRequest)} 相互独立，共用 JSON 解析与长度兜底工具。</p>
     */
    public ArticleReviewVO review(ArticleReviewRequest request) {
        AiSettings settings = aiConfigService.settings();
        if (!settings.agentReady()) {
            throw new BusinessException("AI 服务未启用或未配置 Chat 模型");
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(message("system", REVIEW_SYSTEM_PROMPT));
        messages.add(message("user", buildReviewPrompt(request)));

        AiClient.ToolChatResult result = aiClient.chatWithTools(
                settings, settings.chatModel(), REVIEW_MAX_TOKENS, messages, List.of());

        return parseReviewResult(result.content());
    }

    /** 拼接标题、可选的摘要 / SEO 信息与正文，正文截断到 6000 字符。 */
    private String buildReviewPrompt(ArticleReviewRequest request) {
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.length() > CONTENT_LIMIT) {
            content = content.substring(0, CONTENT_LIMIT);
        }
        StringBuilder prompt = new StringBuilder();
        prompt.append("标题：").append(request.getTitle() == null ? "" : request.getTitle().trim());
        appendOptional(prompt, "摘要", request.getSummary());
        appendOptional(prompt, "SEO 标题", request.getSeoTitle());
        appendOptional(prompt, "SEO 描述", request.getSeoDescription());
        prompt.append("\n\n正文：").append(content);
        return prompt.toString();
    }

    private void appendOptional(StringBuilder prompt, String label, String value) {
        if (StringUtils.hasText(value)) {
            prompt.append('\n').append(label).append("：").append(value.trim());
        }
    }

    /** 解析审稿 JSON：缺失字段用默认值，分值 clamp 到 0-100，问题逐项校验枚举与截断。 */
    private ArticleReviewVO parseReviewResult(String content) {
        String raw = StringUtils.hasText(content) ? content.trim() : "";
        if (!StringUtils.hasText(raw)) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }

        String json = extractJson(raw);
        JsonNode root;
        try {
            root = objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("AI 文章审稿返回内容解析失败: {}", e.getMessage());
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }
        if (root == null || !root.isObject()) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }

        ArticleReviewVO vo = new ArticleReviewVO();
        vo.setScore(score(root, "score"));
        vo.setDimensions(parseDimensions(root.path("dimensions").isObject()
                ? root.path("dimensions") : root));
        vo.setIssues(parseIssues(root.path("issues")));
        vo.setSummary(clamp(text(root, "summary"), REVIEW_SUMMARY_LIMIT));
        return vo;
    }

    /** 四个维度分值，缺失或非数字时回退到默认值，并统一 clamp 到 0-100。 */
    private ArticleReviewVO.DimensionsVO parseDimensions(JsonNode node) {
        ArticleReviewVO.DimensionsVO dimensions = new ArticleReviewVO.DimensionsVO();
        dimensions.setTitle(score(node, "title"));
        dimensions.setSeo(score(node, "seo"));
        dimensions.setReadability(score(node, "readability"));
        dimensions.setTypos(score(node, "typos"));
        return dimensions;
    }

    /** 读取 0-100 的整数分值：兼容数字、数字字符串与 {"score": 86} 形式，缺省用默认值。 */
    private int score(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.path(field);
        if (value != null && value.isObject()) {
            value = value.path("score");
        }
        int score = REVIEW_DEFAULT_SCORE;
        if (value != null && value.isNumber()) {
            score = (int) Math.round(value.asDouble());
        } else if (value != null && value.isTextual() && StringUtils.hasText(value.asText())) {
            try {
                score = (int) Math.round(Double.parseDouble(value.asText().trim()));
            } catch (NumberFormatException e) {
                score = REVIEW_DEFAULT_SCORE;
            }
        }
        return clampScore(score);
    }

    private int clampScore(int value) {
        if (value < 0) {
            return 0;
        }
        return Math.min(value, SCORE_MAX);
    }

    /** 问题列表：跳过非对象与全空条目，type / severity 非法时归入默认枚举，最多 20 条。 */
    private List<ArticleReviewVO.IssueVO> parseIssues(JsonNode issuesNode) {
        List<ArticleReviewVO.IssueVO> issues = new ArrayList<>();
        if (issuesNode == null || !issuesNode.isArray()) {
            return issues;
        }
        for (JsonNode item : issuesNode) {
            if (item == null || !item.isObject()) {
                continue;
            }
            String quote = clamp(text(item, "quote"), REVIEW_QUOTE_LIMIT);
            String message = clamp(text(item, "message"), REVIEW_MESSAGE_LIMIT);
            String suggestion = clamp(text(item, "suggestion"), REVIEW_SUGGESTION_LIMIT);
            if (!StringUtils.hasText(quote) && !StringUtils.hasText(message)
                    && !StringUtils.hasText(suggestion)) {
                continue;
            }
            ArticleReviewVO.IssueVO issue = new ArticleReviewVO.IssueVO();
            issue.setType(normalizeEnum(text(item, "type"), REVIEW_ISSUE_TYPES, REVIEW_DEFAULT_ISSUE_TYPE));
            issue.setSeverity(normalizeEnum(text(item, "severity"), REVIEW_SEVERITIES, REVIEW_DEFAULT_SEVERITY));
            issue.setQuote(quote);
            issue.setMessage(message);
            issue.setSuggestion(suggestion);
            issues.add(issue);
            if (issues.size() >= REVIEW_MAX_ISSUES) {
                break;
            }
        }
        return issues;
    }

    /** 枚举归一化：忽略大小写与空白，非法值回退到默认枚举。 */
    private String normalizeEnum(String value, Set<String> allowed, String fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        String upper = value.trim().toUpperCase(Locale.ROOT);
        return allowed.contains(upper) ? upper : fallback;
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

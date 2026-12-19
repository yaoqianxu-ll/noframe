package com.noframe.inspiration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.service.AiClient;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.inspiration.dto.InspirationCreateRequest;
import com.noframe.inspiration.dto.InspirationUpdateRequest;
import com.noframe.inspiration.entity.BlogInspiration;
import com.noframe.inspiration.mapper.BlogInspirationMapper;
import com.noframe.inspiration.vo.InspirationOutlineVO;
import com.noframe.inspiration.vo.InspirationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 灵感收集箱服务：按用户隔离的增删改查，并支持调用 AI 把一条灵感扩写成写作提纲。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InspirationService {

    private static final String SOURCE_WEB = "WEB";
    private static final int STATUS_INBOX = 0;
    private static final int STATUS_ORGANIZED = 1;
    private static final int MAX_TOKENS = 1200;
    private static final int CONTENT_LIMIT = 2000;
    private static final int TITLE_LIMIT = 200;
    private static final int OUTLINE_LIMIT = 8000;

    private static final String OUTLINE_SYSTEM_PROMPT = """
            你是中文写作助手。请把用户提供的一条灵感扩展成一篇博客文章的写作提纲。
            要求：
            1. 只输出严格的 JSON，不要输出任何解释文字，也不要使用 Markdown 代码块包裹。
            2. 输出格式为：{"title":"...","outline":"..."}
            3. title 为拟定的文章标题，精炼有力，不超过 30 个字。
            4. outline 为 Markdown 格式的写作提纲，包含各级标题（# / ## / ###）与每个部分的要点，结构清晰、可落地。
            """;

    private final BlogInspirationMapper inspirationMapper;
    private final AiConfigService aiConfigService;
    private final AiClient aiClient;
    private final ObjectMapper objectMapper;

    /**
     * 当前用户的灵感分页：支持状态、类型精确筛选与关键词模糊搜索，按 id 倒序。
     */
    public PageResult<InspirationVO> page(Long userId, long page, long pageSize,
                                          Integer status, String type, String keyword) {
        LambdaQueryWrapper<BlogInspiration> wrapper = new LambdaQueryWrapper<BlogInspiration>()
                .eq(BlogInspiration::getUserId, userId)
                .orderByDesc(BlogInspiration::getId);
        if (status != null) {
            wrapper.eq(BlogInspiration::getStatus, status);
        }
        if (StringUtils.hasText(type)) {
            wrapper.eq(BlogInspiration::getType, type.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogInspiration::getContent, value)
                    .or().like(BlogInspiration::getUrl, value));
        }
        Page<BlogInspiration> result = inspirationMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    /**
     * 灵感详情：非本人或不存在均返回 404。
     */
    public InspirationVO detail(Long userId, Long id) {
        return toVO(getOwnedOrThrow(userId, id));
    }

    @Transactional
    public InspirationVO create(Long userId, InspirationCreateRequest request) {
        BlogInspiration inspiration = new BlogInspiration();
        inspiration.setUserId(userId);
        inspiration.setType(request.getType().trim());
        inspiration.setContent(trimToEmpty(request.getContent()));
        inspiration.setUrl(trimToNull(request.getUrl()));
        inspiration.setImageUrl(trimToNull(request.getImageUrl()));
        inspiration.setSource("SHARE".equalsIgnoreCase(request.getSource()) ? "SHARE" : SOURCE_WEB);
        inspiration.setStatus(STATUS_INBOX);
        inspirationMapper.insert(inspiration);
        return toVO(inspiration);
    }

    @Transactional
    public InspirationVO update(Long userId, Long id, InspirationUpdateRequest request) {
        BlogInspiration inspiration = getOwnedOrThrow(userId, id);
        inspiration.setType(request.getType().trim());
        inspiration.setContent(trimToEmpty(request.getContent()));
        inspiration.setUrl(trimToNull(request.getUrl()));
        inspiration.setImageUrl(trimToNull(request.getImageUrl()));
        if (request.getStatus() != null) {
            inspiration.setStatus(request.getStatus());
        }
        inspirationMapper.updateById(inspiration);
        return toVO(inspiration);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        getOwnedOrThrow(userId, id);
        inspirationMapper.deleteById(id);
    }

    /**
     * 调用 AI 把灵感扩写成写作提纲，成功后把提纲保存到记录并返回 {title, outline}。
     */
    @Transactional
    public InspirationOutlineVO generateOutline(Long userId, Long id) {
        BlogInspiration inspiration = getOwnedOrThrow(userId, id);

        AiSettings settings = aiConfigService.settings();
        if (!settings.agentReady()) {
            throw new BusinessException("AI 服务未启用或未配置 Chat 模型");
        }

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(message("system", OUTLINE_SYSTEM_PROMPT));
        messages.add(message("user", buildUserPrompt(inspiration)));

        AiClient.ToolChatResult result = aiClient.chatWithTools(
                settings, settings.chatModel(), MAX_TOKENS, messages, List.of());

        InspirationOutlineVO outlineVO = parseOutline(result.content());
        inspiration.setOutline(outlineVO.getOutline());
        inspiration.setOutlineTitle(StringUtils.hasText(outlineVO.getTitle()) ? outlineVO.getTitle() : null);
        inspirationMapper.updateById(inspiration);
        return outlineVO;
    }

    /**
     * 标记灵感已转为文章：状态置为「已整理」并记录文章 ID。
     */
    @Transactional
    public InspirationVO convert(Long userId, Long id, Long articleId) {
        BlogInspiration inspiration = getOwnedOrThrow(userId, id);
        inspiration.setStatus(STATUS_ORGANIZED);
        inspiration.setArticleId(articleId);
        inspirationMapper.updateById(inspiration);
        return toVO(inspiration);
    }

    private BlogInspiration getOwnedOrThrow(Long userId, Long id) {
        BlogInspiration inspiration = id == null ? null : inspirationMapper.selectById(id);
        if (inspiration == null || !userId.equals(inspiration.getUserId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "灵感不存在");
        }
        return inspiration;
    }

    private String buildUserPrompt(BlogInspiration inspiration) {
        StringBuilder builder = new StringBuilder();
        builder.append("类型：").append(inspiration.getType()).append('\n');
        if (StringUtils.hasText(inspiration.getUrl())) {
            builder.append("链接：").append(inspiration.getUrl()).append('\n');
        }
        String content = inspiration.getContent() == null ? "" : inspiration.getContent().trim();
        if (StringUtils.hasText(content)) {
            builder.append("灵感：").append(content);
        }
        return builder.toString();
    }

    /** 解析模型返回的 JSON 文本，容错处理并做长度兜底。 */
    private InspirationOutlineVO parseOutline(String content) {
        String raw = StringUtils.hasText(content) ? content.trim() : "";
        if (!StringUtils.hasText(raw)) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }
        String json = extractJson(raw);
        JsonNode root;
        try {
            root = objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("AI 灵感提纲返回内容解析失败: {}", e.getMessage());
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }
        if (root == null || !root.isObject()) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }
        String title = clamp(text(root, "title"), TITLE_LIMIT);
        String outline = clamp(text(root, "outline"), OUTLINE_LIMIT);
        if (!StringUtils.hasText(outline)) {
            throw new BusinessException("AI 返回内容无法解析，请稍后重试");
        }
        return new InspirationOutlineVO(title, outline);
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

    private String text(JsonNode root, String field) {
        JsonNode node = root.path(field);
        if (node.isMissingNode() || node.isNull()) {
            return "";
        }
        return node.asText("").trim();
    }

    private Map<String, Object> message(String role, String content) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private String trimToEmpty(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > CONTENT_LIMIT ? trimmed.substring(0, CONTENT_LIMIT) : trimmed;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String clamp(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    private InspirationVO toVO(BlogInspiration inspiration) {
        InspirationVO vo = new InspirationVO();
        vo.setId(inspiration.getId());
        vo.setType(inspiration.getType());
        vo.setContent(inspiration.getContent());
        vo.setUrl(inspiration.getUrl());
        vo.setImageUrl(inspiration.getImageUrl());
        vo.setSource(inspiration.getSource());
        vo.setStatus(inspiration.getStatus());
        vo.setOutline(inspiration.getOutline());
        vo.setOutlineTitle(inspiration.getOutlineTitle());
        vo.setArticleId(inspiration.getArticleId());
        vo.setCreateTime(inspiration.getCreateTime());
        vo.setUpdateTime(inspiration.getUpdateTime());
        return vo;
    }
}

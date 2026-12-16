package com.noframe.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.dto.AiConversationDistillRequest;
import com.noframe.ai.entity.AiConversation;
import com.noframe.ai.entity.AiMessage;
import com.noframe.ai.mapper.AiConversationMapper;
import com.noframe.ai.mapper.AiMessageMapper;
import com.noframe.ai.vo.AiConversationDetailVO;
import com.noframe.ai.vo.AiConversationVO;
import com.noframe.ai.vo.AiDistillResultVO;
import com.noframe.ai.vo.AiMessageVO;
import com.noframe.ai.vo.AiSearchResultVO;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.service.ArticleService;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.note.dto.NoteRequest;
import com.noframe.note.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * AI 会话持久化、历史读取与对话沉淀。
 */
@Service
@RequiredArgsConstructor
public class AiConversationService {

    private static final int WORKSPACE_CONVERSATIONS = 50;
    private static final int HISTORY_LIMIT = 20;
    private static final int MESSAGE_LIMIT = 500;
    private static final int DISTILL_TITLE_LIMIT = 200;
    private static final DateTimeFormatter DISTILL_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AiConversationMapper conversationMapper;
    private final AiMessageMapper messageMapper;
    private final ObjectMapper objectMapper;
    private final ArticleService articleService;
    private final NoteService noteService;

    @Transactional
    public TurnContext startTurn(Long userId, Long conversationId, String question) {
        if (userId == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        AiConversation conversation;
        if (conversationId == null) {
            conversation = new AiConversation();
            conversation.setUserId(userId);
            conversation.setTitle(titleFromQuestion(question));
            conversation.setSummary("");
            conversation.setMessageCount(0);
            conversation.setLastMessageAt(now);
            conversationMapper.insert(conversation);
        } else {
            conversation = requireOwned(userId, conversationId);
        }

        AiMessage message = new AiMessage();
        message.setConversationId(conversation.getId());
        message.setUserId(userId);
        message.setRole("USER");
        message.setContent(question);
        message.setModel("");
        messageMapper.insert(message);

        conversation.setMessageCount((conversation.getMessageCount() == null ? 0 : conversation.getMessageCount()) + 1);
        conversation.setLastMessageAt(now);
        conversationMapper.updateById(conversation);
        return new TurnContext(conversation.getId(), message.getId(), conversation.getTitle());
    }

    public List<Map<String, String>> history(Long conversationId, Long beforeMessageId, int limit) {
        int size = Math.max(1, Math.min(HISTORY_LIMIT, limit));
        LambdaQueryWrapper<AiMessage> wrapper = new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, conversationId);
        if (beforeMessageId != null) {
            wrapper.lt(AiMessage::getId, beforeMessageId);
        }
        List<AiMessage> rows = new ArrayList<>(messageMapper.selectList(wrapper
                .orderByDesc(AiMessage::getId)
                .last("LIMIT " + size)));
        Collections.reverse(rows);
        List<Map<String, String>> result = new ArrayList<>();
        for (AiMessage row : rows) {
            if (!StringUtils.hasText(row.getContent())) {
                continue;
            }
            result.add(Map.of(
                    "role", "ASSISTANT".equalsIgnoreCase(row.getRole()) ? "assistant" : "user",
                    "content", row.getContent().trim()));
        }
        return result;
    }

    @Transactional
    public void completeTurn(Long conversationId, String content, List<AiSearchResultVO> results, String model) {
        if (conversationId == null || !StringUtils.hasText(content)) {
            return;
        }
        AiConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            return;
        }
        AiMessage message = new AiMessage();
        message.setConversationId(conversationId);
        message.setUserId(conversation.getUserId());
        message.setRole("ASSISTANT");
        message.setContent(content);
        message.setSourcesJson(writeSources(results));
        message.setModel(model == null ? "" : model);
        messageMapper.insert(message);

        LocalDateTime now = LocalDateTime.now();
        conversation.setMessageCount((conversation.getMessageCount() == null ? 0 : conversation.getMessageCount()) + 1);
        conversation.setLastMessageAt(now);
        if (!StringUtils.hasText(conversation.getSummary())) {
            conversation.setSummary(compact(content, 160));
        }
        conversationMapper.updateById(conversation);
    }

    public List<AiConversationVO> list(Long userId) {
        return conversationMapper.selectList(new LambdaQueryWrapper<AiConversation>()
                        .eq(AiConversation::getUserId, userId)
                        .orderByDesc(AiConversation::getLastMessageAt)
                        .orderByDesc(AiConversation::getUpdateTime)
                        .orderByDesc(AiConversation::getId)
                        .last("LIMIT " + WORKSPACE_CONVERSATIONS))
                .stream().map(this::toConversationVO).toList();
    }

    public Long latestConversationId(Long userId) {
        AiConversation latest = conversationMapper.selectOne(new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getUserId, userId)
                .orderByDesc(AiConversation::getLastMessageAt)
                .orderByDesc(AiConversation::getId)
                .last("LIMIT 1"));
        return latest == null ? null : latest.getId();
    }

    public AiConversationDetailVO detail(Long userId, Long conversationId) {
        AiConversation conversation = requireOwned(userId, conversationId);
        AiConversationDetailVO detail = new AiConversationDetailVO();
        detail.setConversation(toConversationVO(conversation));
        detail.setMessages(messages(conversationId));
        return detail;
    }

    public List<AiMessageVO> messages(Long conversationId) {
        return messageMapper.selectList(new LambdaQueryWrapper<AiMessage>()
                        .eq(AiMessage::getConversationId, conversationId)
                        .orderByAsc(AiMessage::getId)
                        .last("LIMIT " + MESSAGE_LIMIT))
                .stream().map(this::toMessageVO).toList();
    }

    @Transactional
    public AiConversationVO rename(Long userId, Long conversationId, String title) {
        AiConversation conversation = requireOwned(userId, conversationId);
        conversation.setTitle(compact(title, 15));
        conversationMapper.updateById(conversation);
        return toConversationVO(conversation);
    }

    @Transactional
    public void delete(Long userId, Long conversationId) {
        requireOwned(userId, conversationId);
        messageMapper.delete(new LambdaQueryWrapper<AiMessage>()
                .eq(AiMessage::getConversationId, conversationId));
        conversationMapper.deleteById(conversationId);
    }

    /**
     * 把一次会话整理成结构化 Markdown，并直接创建笔记草稿或文章草稿。
     */
    @Transactional
    public AiDistillResultVO distill(Long userId, Long conversationId, AiConversationDistillRequest request) {
        AiConversation conversation = requireOwned(userId, conversationId);
        List<AiMessageVO> messages = messages(conversationId);
        if (messages.isEmpty()) {
            throw new BusinessException("这段对话还没有可整理的内容");
        }
        String title = StringUtils.hasText(request.getTitle())
                ? compact(request.getTitle(), DISTILL_TITLE_LIMIT)
                : compact("对话整理：" + conversation.getTitle(), DISTILL_TITLE_LIMIT);
        String summary = buildSummary(messages);
        String content = buildMarkdown(conversation, messages);

        AiDistillResultVO result = new AiDistillResultVO();
        result.setType(request.getType());
        result.setTitle(title);
        if ("article".equalsIgnoreCase(request.getType())) {
            ArticleRequest article = new ArticleRequest();
            article.setTitle(title);
            article.setSummary(summary);
            article.setContent(content);
            article.setStatus(0);
            article.setCategoryId(request.getCategoryId());
            article.setTagIds(List.of());
            ArticleVO created = articleService.createByUser(article, userId);
            result.setId(created.getId());
            result.setUrl("/studio/edit/" + created.getId());
            result.setMessage("已保存为文章草稿，可前往创作中心继续编辑");
        } else {
            NoteRequest note = new NoteRequest();
            note.setTitle(title);
            note.setSummary(summary);
            note.setContent(content);
            note.setStatus(0);
            note.setCategoryId(request.getCategoryId());
            note.setTagIds(List.of());
            result.setId(noteService.create(note).getId());
            result.setMessage("已保存为笔记草稿，可在管理后台继续编辑");
        }
        return result;
    }

    private AiConversation requireOwned(Long userId, Long conversationId) {
        AiConversation conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "对话不存在");
        }
        if (!Objects.equals(conversation.getUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权访问这段对话");
        }
        return conversation;
    }

    private String titleFromQuestion(String question) {
        String title = compact(question, 48);
        return StringUtils.hasText(title) ? title : "新对话";
    }

    private String buildSummary(List<AiMessageVO> messages) {
        for (AiMessageVO message : messages) {
            if ("ASSISTANT".equalsIgnoreCase(message.getRole()) && StringUtils.hasText(message.getContent())) {
                return compact(message.getContent().replaceAll("[#*`>\\-]+", " "), 180);
            }
        }
        for (AiMessageVO message : messages) {
            if ("USER".equalsIgnoreCase(message.getRole())) {
                return compact(message.getContent(), 180);
            }
        }
        return "";
    }

    private String buildMarkdown(AiConversation conversation, List<AiMessageVO> messages) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("> 由 NOFRAME 数字分身整理于 ")
                .append(LocalDateTime.now().format(DISTILL_DATE))
                .append("，原始会话《").append(conversation.getTitle()).append("》。\n\n");
        markdown.append("## 对话记录\n\n");
        int turn = 0;
        for (AiMessageVO message : messages) {
            if ("USER".equalsIgnoreCase(message.getRole())) {
                turn += 1;
                markdown.append("### 问题 ").append(turn).append("\n\n");
                markdown.append(message.getContent() == null ? "" : message.getContent().trim()).append("\n\n");
            } else if ("ASSISTANT".equalsIgnoreCase(message.getRole())) {
                markdown.append("### 数字分身回答\n\n");
                markdown.append(message.getContent() == null ? "" : message.getContent().trim()).append("\n\n");
            }
        }
        List<String> references = collectReferences(messages);
        if (!references.isEmpty()) {
            markdown.append("## 参考资料\n\n");
            references.forEach(reference -> markdown.append("- ").append(reference).append('\n'));
        }
        return markdown.toString().trim();
    }

    private List<String> collectReferences(List<AiMessageVO> messages) {
        Map<String, String> unique = new LinkedHashMap<>();
        for (AiMessageVO message : messages) {
            if (message.getSources() == null) {
                continue;
            }
            for (Map<String, Object> source : message.getSources()) {
                String title = value(source.get("title"));
                String url = value(source.get("url"));
                if (!StringUtils.hasText(title)) {
                    continue;
                }
                String key = title + "|" + url;
                unique.putIfAbsent(key, StringUtils.hasText(url)
                        ? "[" + title + "](" + url + ")" : title);
            }
        }
        return new ArrayList<>(unique.values());
    }

    private String writeSources(List<AiSearchResultVO> results) {
        if (results == null || results.isEmpty()) {
            return null;
        }
        List<Map<String, Object>> sources = new ArrayList<>();
        for (int i = 0; i < results.size(); i++) {
            AiSearchResultVO result = results.get(i);
            Map<String, Object> source = new LinkedHashMap<>();
            source.put("index", i + 1);
            source.put("title", result.getTitle());
            source.put("type", result.getType());
            source.put("url", result.getUrl());
            source.put("heading", result.getHeading());
            source.put("snippet", result.getSnippet());
            sources.add(source);
        }
        try {
            return objectMapper.writeValueAsString(sources);
        } catch (Exception e) {
            return null;
        }
    }

    private List<Map<String, Object>> readSources(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private AiConversationVO toConversationVO(AiConversation conversation) {
        AiConversationVO vo = new AiConversationVO();
        vo.setId(conversation.getId());
        vo.setTitle(conversation.getTitle());
        vo.setSummary(conversation.getSummary());
        vo.setMessageCount(conversation.getMessageCount());
        vo.setLastMessageAt(conversation.getLastMessageAt());
        vo.setUpdateTime(conversation.getUpdateTime());
        return vo;
    }

    private AiMessageVO toMessageVO(AiMessage message) {
        AiMessageVO vo = new AiMessageVO();
        vo.setId(message.getId());
        vo.setRole(message.getRole());
        vo.setContent(message.getContent());
        vo.setSources(readSources(message.getSourcesJson()));
        vo.setModel(message.getModel());
        vo.setCreateTime(message.getCreateTime());
        return vo;
    }

    private String compact(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String text = value.replaceAll("\\s+", " ").trim();
        if (text.length() <= maxLength) {
            return text;
        }
        int end = maxLength;
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }

    private String value(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    public record TurnContext(Long conversationId, Long userMessageId, String title) {
    }
}

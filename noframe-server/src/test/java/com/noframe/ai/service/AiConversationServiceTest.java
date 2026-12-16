package com.noframe.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.dto.AiConversationDistillRequest;
import com.noframe.ai.entity.AiConversation;
import com.noframe.ai.entity.AiMessage;
import com.noframe.ai.mapper.AiConversationMapper;
import com.noframe.ai.mapper.AiMessageMapper;
import com.noframe.ai.vo.AiConversationVO;
import com.noframe.ai.vo.AiDistillResultVO;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.service.ArticleService;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.note.dto.NoteRequest;
import com.noframe.note.service.NoteService;
import com.noframe.note.vo.NoteVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 对话沉淀与归属校验测试。
 */
@ExtendWith(MockitoExtension.class)
class AiConversationServiceTest {

    @Mock
    private AiConversationMapper conversationMapper;
    @Mock
    private AiMessageMapper messageMapper;
    @Mock
    private ArticleService articleService;
    @Mock
    private NoteService noteService;

    private AiConversationService service;

    @BeforeEach
    void setUp() {
        service = new AiConversationService(conversationMapper, messageMapper,
                new ObjectMapper(), articleService, noteService);
    }

    @Test
    void shouldDistillConversationIntoArticleDraft() {
        when(conversationMapper.selectById(10L)).thenReturn(conversation(1L));
        when(messageMapper.selectList(any())).thenReturn(List.of(
                message("USER", "NOFRAME 是什么？", null),
                message("ASSISTANT", "NOFRAME 是一个个人数字实验室。",
                        "[{\"index\":1,\"title\":\"关于 NOFRAME\",\"url\":\"/about\"}]")));
        ArticleVO created = new ArticleVO();
        created.setId(99L);
        when(articleService.createByUser(any(ArticleRequest.class), eq(1L))).thenReturn(created);

        AiConversationDistillRequest request = new AiConversationDistillRequest();
        request.setType("article");
        request.setTitle("整理稿");
        AiDistillResultVO result = service.distill(1L, 10L, request);

        assertEquals("article", result.getType());
        assertEquals(99L, result.getId());
        assertEquals("/studio/edit/99", result.getUrl());
        ArgumentCaptor<ArticleRequest> captor = ArgumentCaptor.forClass(ArticleRequest.class);
        verify(articleService).createByUser(captor.capture(), eq(1L));
        ArticleRequest payload = captor.getValue();
        assertEquals("整理稿", payload.getTitle());
        assertEquals(0, payload.getStatus());
        assertTrue(payload.getContent().contains("## 对话记录"));
        assertTrue(payload.getContent().contains("### 问题 1"));
        assertTrue(payload.getContent().contains("[关于 NOFRAME](/about)"));
    }

    @Test
    void shouldDistillConversationIntoNoteDraft() {
        when(conversationMapper.selectById(10L)).thenReturn(conversation(1L));
        when(messageMapper.selectList(any())).thenReturn(List.of(
                message("USER", "帮我梳理一下", null),
                message("ASSISTANT", "可以按三个步骤来。", "[]")));
        NoteVO created = new NoteVO();
        created.setId(88L);
        when(noteService.create(any(NoteRequest.class))).thenReturn(created);

        AiConversationDistillRequest request = new AiConversationDistillRequest();
        request.setType("note");
        AiDistillResultVO result = service.distill(1L, 10L, request);

        assertEquals("note", result.getType());
        assertEquals(88L, result.getId());
        ArgumentCaptor<NoteRequest> captor = ArgumentCaptor.forClass(NoteRequest.class);
        verify(noteService).create(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        assertTrue(captor.getValue().getContent().contains("数字分身回答"));
    }

    @Test
    void shouldRejectAnotherUsersConversation() {
        when(conversationMapper.selectById(10L)).thenReturn(conversation(2L));
        AiConversationDistillRequest request = new AiConversationDistillRequest();
        request.setType("article");

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.distill(1L, 10L, request));

        assertEquals("无权访问这段对话", error.getMessage());
        verify(articleService, never()).createByUser(any(), any());
        verify(noteService, never()).create(any());
    }

    @Test
    void renamesConversationWithinFifteenCharacters() {
        when(conversationMapper.selectById(10L)).thenReturn(conversation(1L));

        AiConversationVO renamed = service.rename(1L, 10L, "这是一个超过十五个字的会话标题用来测试截断");

        assertEquals("这是一个超过十五个字的会话标题", renamed.getTitle());
        verify(conversationMapper).updateById(any(AiConversation.class));
    }

    private AiConversation conversation(Long userId) {
        AiConversation conversation = new AiConversation();
        conversation.setId(10L);
        conversation.setUserId(userId);
        conversation.setTitle("关于 NOFRAME");
        return conversation;
    }

    private AiMessage message(String role, String content, String sourcesJson) {
        AiMessage message = new AiMessage();
        message.setRole(role);
        message.setContent(content);
        message.setSourcesJson(sourcesJson);
        return message;
    }
}

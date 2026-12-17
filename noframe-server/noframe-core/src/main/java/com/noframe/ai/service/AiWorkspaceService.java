package com.noframe.ai.service;

import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.vo.AiConversationDetailVO;
import com.noframe.ai.vo.AiConversationVO;
import com.noframe.ai.vo.AiMemoryVO;
import com.noframe.ai.vo.AiMessageVO;
import com.noframe.ai.vo.AiPersonaVO;
import com.noframe.ai.vo.AiSkillShortcutVO;
import com.noframe.ai.vo.AiSkillVO;
import com.noframe.ai.vo.AiSuggestionVO;
import com.noframe.ai.vo.AiWorkspaceVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 数字分身工作台聚合：公开人设 +（登录用户的）会话、消息与长期记忆。
 */
@Service
@RequiredArgsConstructor
public class AiWorkspaceService {

    private final AiConfigService configService;
    private final AiConversationService conversationService;
    private final AiMemoryService memoryService;
    private final AiSkillService skillService;

    public AiWorkspaceVO workspace(Long userId, Long conversationId) {
        AiSettings settings = configService.settings();
        AiWorkspaceVO workspace = new AiWorkspaceVO();
        workspace.setPersona(persona(settings));
        workspace.setSuggestions(suggestions(userId, settings));
        workspace.setModel(settings.chatModel());
        Map<String, String> models = new LinkedHashMap<>();
        models.put("chat", settings.chatModel());
        models.put("reasoning", settings.effectiveReasoningModel());
        workspace.setModels(models);
        workspace.setMemoryEnabled(settings.memoryEnabled());
        workspace.setConversations(List.of());
        workspace.setMessages(List.of());
        workspace.setMemories(List.of());
        List<AiSkillVO> skills = skillService.list(userId);
        List<AiSkillShortcutVO> shortcuts = skillService.shortcuts(userId, null, 12);
        workspace.setSkills(skills);
        workspace.setSkillShortcuts(shortcuts);

        if (userId == null) {
            return workspace;
        }
        List<AiConversationVO> conversations = conversationService.list(userId);
        workspace.setConversations(conversations);
        workspace.setMemories(memoryService.listForUser(userId));
        if (conversationId != null) {
            AiConversationDetailVO detail = conversationService.detail(userId, conversationId);
            workspace.setActiveConversationId(conversationId);
            workspace.setMessages(detail.getMessages());
        } else {
            Long latest = conversationService.latestConversationId(userId);
            workspace.setActiveConversationId(latest);
            workspace.setMessages(latest == null ? List.of() : conversationService.messages(latest));
        }
        return workspace;
    }

    private AiPersonaVO persona(AiSettings settings) {
        AiPersonaVO persona = new AiPersonaVO();
        persona.setName(settings.personaName());
        persona.setTitle(settings.personaTitle());
        persona.setPortrait(settings.personaAvatar());
        persona.setDescription(settings.personaDescription());
        persona.setStatus(settings.memoryEnabled() ? "在线 · 可跨会话记忆" : "在线 · 即时交流");
        return persona;
    }

    private List<AiSuggestionVO> suggestions(Long userId, AiSettings settings) {
        List<AiSuggestionVO> items = new ArrayList<>();
        items.add(new AiSuggestionVO("s1", "站点技术架构", "NOFRAME 的技术架构是怎样的？"));
        items.add(new AiSuggestionVO("s2", "推荐一篇内容", "推荐一篇值得读的文章，并说明推荐理由。"));
        items.add(new AiSuggestionVO("s3", "最近的学习笔记", "最近有哪些学习笔记？"));
        if (settings.memoryEnabled() && userId != null) {
            items.add(new AiSuggestionVO("s4", "记住我的偏好", "请记住：我喜欢先看结论，再看简洁的依据。"));
        } else {
            items.add(new AiSuggestionVO("s4", "认识数字分身", "介绍一下你自己，以及你能帮我做什么。"));
        }
        return items;
    }
}

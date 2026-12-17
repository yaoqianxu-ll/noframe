package com.noframe.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.dto.AiMemoryRequest;
import com.noframe.ai.entity.AiMemory;
import com.noframe.ai.mapper.AiMemoryMapper;
import com.noframe.ai.vo.AiMemoryVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 访客长期记忆：显式指令自动沉淀、手动管理，并在后续会话中注入数字分身上下文。
 */
@Service
@RequiredArgsConstructor
public class AiMemoryService {

    private static final int MAX_MANAGE_ITEMS = 100;
    private static final Pattern REMEMBER_PATTERN =
            Pattern.compile("^(?:请|麻烦)?(?:帮我)?记住(?:一下)?[：:，,\\s]*(.+)$");
    private static final Pattern AGREEMENT_PATTERN = Pattern.compile(".*以后(?:请|都|默认|每次).+");
    private static final Pattern PREFERENCE_PATTERN = Pattern.compile(".*我(?:更|最|比较)?(?:喜欢|偏好|习惯|希望|不喜欢|讨厌).+");
    private static final Pattern ADDRESS_PATTERN = Pattern.compile(".*(?:叫我|称呼我|我的名字是).+");

    private final AiMemoryMapper memoryMapper;
    private final AiConfigService configService;

    public List<AiMemoryVO> listForUser(Long userId) {
        return memoryMapper.selectList(new LambdaQueryWrapper<AiMemory>()
                        .eq(AiMemory::getUserId, userId)
                        .orderByDesc(AiMemory::getEnabled)
                        .orderByDesc(AiMemory::getUpdateTime)
                        .orderByDesc(AiMemory::getId)
                        .last("LIMIT " + MAX_MANAGE_ITEMS))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public AiMemoryVO create(Long userId, AiMemoryRequest request) {
        AiSettings settings = configService.settings();
        if (!settings.memoryEnabled()) {
            throw new BusinessException("长期记忆当前未开启");
        }
        return toVO(save(userId, request.getContent(), normalizeCategory(request.getCategory()),
                request.getEnabled() == null || request.getEnabled(), null, settings.memoryMaxItems()));
    }

    @Transactional
    public AiMemoryVO update(Long userId, Long id, AiMemoryRequest request) {
        AiMemory memory = requireOwned(userId, id);
        AiSettings settings = configService.settings();
        boolean enabled = request.getEnabled() == null
                ? (memory.getEnabled() != null && memory.getEnabled() == 1)
                : request.getEnabled();
        if (!settings.memoryEnabled() && enabled) {
            throw new BusinessException("长期记忆当前未开启");
        }
        String content = normalizeContent(request.getContent());
        AiMemory duplicate = memoryMapper.selectOne(new LambdaQueryWrapper<AiMemory>()
                .eq(AiMemory::getUserId, userId)
                .eq(AiMemory::getContent, content)
                .ne(AiMemory::getId, id)
                .last("LIMIT 1"));
        if (duplicate != null) {
            throw new BusinessException(ResultCode.CONFLICT, "相同的记忆已经存在");
        }
        memory.setContent(content);
        memory.setCategory(normalizeCategory(request.getCategory()));
        memory.setEnabled(enabled ? 1 : 0);
        memoryMapper.updateById(memory);
        if (enabled) {
            trimToLimit(userId, settings.memoryMaxItems());
        }
        return toVO(memoryMapper.selectById(id));
    }

    public void delete(Long userId, Long id) {
        requireOwned(userId, id);
        memoryMapper.deleteById(id);
    }

    /**
     * 取当前启用的记忆用于系统提示词，并记录最近使用时间。
     */
    public List<AiMemoryVO> promptMemories(Long userId, int limit) {
        if (userId == null) {
            return List.of();
        }
        AiSettings settings = configService.settings();
        if (!settings.memoryEnabled()) {
            return List.of();
        }
        int size = Math.max(1, Math.min(50, limit));
        List<AiMemory> memories = memoryMapper.selectList(new LambdaQueryWrapper<AiMemory>()
                .eq(AiMemory::getUserId, userId)
                .eq(AiMemory::getEnabled, 1)
                .orderByDesc(AiMemory::getUpdateTime)
                .orderByDesc(AiMemory::getId)
                .last("LIMIT " + size));
        if (memories.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        List<Long> ids = memories.stream().map(AiMemory::getId).toList();
        memoryMapper.update(null, new LambdaUpdateWrapper<AiMemory>()
                .in(AiMemory::getId, ids)
                .set(AiMemory::getLastUsedAt, now));
        memories.forEach(memory -> memory.setLastUsedAt(now));
        return memories.stream().map(this::toVO).toList();
    }

    /**
     * 从用户明确发出的记忆指令中提取偏好 / 约定，无需额外调用模型。
     */
    public void extractAndRemember(Long userId, Long conversationId, String message) {
        if (userId == null || !StringUtils.hasText(message)) {
            return;
        }
        AiSettings settings = configService.settings();
        if (!settings.memoryEnabled()) {
            return;
        }
        for (MemoryCandidate candidate : extractCandidates(message)) {
            save(userId, candidate.content(), candidate.category(), true, conversationId,
                    settings.memoryMaxItems());
        }
    }

    static List<MemoryCandidate> extractCandidates(String raw) {
        if (!StringUtils.hasText(raw)) {
            return List.of();
        }
        String normalized = raw.replace('\r', '\n').replaceAll("[ \\t]+", " ").trim();
        Set<String> seen = new LinkedHashSet<>();
        List<MemoryCandidate> result = new ArrayList<>();
        String[] clauses = normalized.split("[。！？!?；;\\n]+");
        for (String clause : clauses) {
            String sentence = clause.trim();
            if (sentence.length() < 4 || sentence.contains("吗")) {
                continue;
            }
            Matcher remember = REMEMBER_PATTERN.matcher(sentence);
            String content;
            if (remember.matches()) {
                content = sentence.substring(sentence.indexOf("记住") + 2).replaceFirst("^[：:，,\\s]+", "");
            } else if (AGREEMENT_PATTERN.matcher(sentence).matches()
                    || PREFERENCE_PATTERN.matcher(sentence).matches()
                    || ADDRESS_PATTERN.matcher(sentence).matches()) {
                content = sentence;
            } else {
                continue;
            }
            content = content.replaceAll("[。！？!?；;，,]+$", "").trim();
            if (content.length() < 3) {
                continue;
            }
            if (content.length() > 300) {
                content = content.substring(0, 300);
            }
            if (seen.add(content)) {
                result.add(new MemoryCandidate(classify(content), content));
            }
            if (result.size() >= 3) {
                break;
            }
        }
        return result;
    }

    private AiMemory save(Long userId, String rawContent, String category, boolean enabled,
                          Long sourceConversationId, int maxItems) {
        String content = normalizeContent(rawContent);
        AiMemory existing = memoryMapper.selectOne(new LambdaQueryWrapper<AiMemory>()
                .eq(AiMemory::getUserId, userId)
                .eq(AiMemory::getContent, content)
                .last("LIMIT 1"));
        if (existing != null) {
            existing.setCategory(category);
            existing.setEnabled(enabled ? 1 : 0);
            if (sourceConversationId != null) {
                existing.setSourceConversationId(sourceConversationId);
            }
            memoryMapper.updateById(existing);
            if (enabled) {
                trimToLimit(userId, maxItems);
            }
            return existing;
        }
        AiMemory memory = new AiMemory();
        memory.setUserId(userId);
        memory.setCategory(category);
        memory.setContent(content);
        memory.setSourceConversationId(sourceConversationId);
        memory.setEnabled(enabled ? 1 : 0);
        memoryMapper.insert(memory);
        if (enabled) {
            trimToLimit(userId, maxItems);
        }
        return memory;
    }

    private void trimToLimit(Long userId, int maxItems) {
        int limit = Math.max(1, Math.min(50, maxItems));
        List<AiMemory> enabled = memoryMapper.selectList(new LambdaQueryWrapper<AiMemory>()
                .eq(AiMemory::getUserId, userId)
                .eq(AiMemory::getEnabled, 1)
                .orderByDesc(AiMemory::getUpdateTime)
                .orderByDesc(AiMemory::getId));
        if (enabled.size() <= limit) {
            return;
        }
        List<Long> overflow = enabled.subList(limit, enabled.size()).stream().map(AiMemory::getId).toList();
        if (!overflow.isEmpty()) {
            memoryMapper.update(null, new LambdaUpdateWrapper<AiMemory>()
                    .in(AiMemory::getId, overflow)
                    .set(AiMemory::getEnabled, 0));
        }
    }

    private AiMemory requireOwned(Long userId, Long id) {
        AiMemory memory = memoryMapper.selectById(id);
        if (memory == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "记忆不存在");
        }
        if (!Objects.equals(memory.getUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作这条记忆");
        }
        return memory;
    }

    private String normalizeContent(String value) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException("记忆内容不能为空");
        }
        String content = value.trim().replaceAll("\\s+", " ");
        if (content.length() > 500) {
            throw new BusinessException("记忆内容不能超过500个字符");
        }
        return content;
    }

    private String normalizeCategory(String value) {
        String category = value == null ? "PREFERENCE" : value.trim().toUpperCase();
        return Set.of("PREFERENCE", "AGREEMENT", "FACT").contains(category) ? category : "FACT";
    }

    private static String classify(String content) {
        if (content.matches(".*(喜欢|偏好|习惯|叫我|称呼|名字|语气|风格).*")) {
            return "PREFERENCE";
        }
        if (content.matches(".*(以后|约定|每次|默认|始终).*")) {
            return "AGREEMENT";
        }
        return "FACT";
    }

    private AiMemoryVO toVO(AiMemory memory) {
        AiMemoryVO vo = new AiMemoryVO();
        vo.setId(memory.getId());
        vo.setCategory(memory.getCategory());
        vo.setContent(memory.getContent());
        vo.setSourceConversationId(memory.getSourceConversationId());
        vo.setEnabled(memory.getEnabled() != null && memory.getEnabled() == 1);
        vo.setLastUsedAt(memory.getLastUsedAt());
        vo.setCreateTime(memory.getCreateTime());
        vo.setUpdateTime(memory.getUpdateTime());
        return vo;
    }

    record MemoryCandidate(String category, String content) {
    }
}

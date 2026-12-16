package com.noframe.ai.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 长期记忆显式指令提取测试。
 */
class AiMemoryServiceTest {

    @Test
    void shouldExtractExplicitRememberInstruction() {
        List<AiMemoryService.MemoryCandidate> candidates =
                AiMemoryService.extractCandidates("请记住：我喜欢先看结论，再看简洁的依据。");

        assertEquals(1, candidates.size());
        assertEquals("我喜欢先看结论，再看简洁的依据", candidates.get(0).content());
        assertEquals("PREFERENCE", candidates.get(0).category());
    }

    @Test
    void shouldExtractAgreementAndSkipQuestions() {
        List<AiMemoryService.MemoryCandidate> candidates =
                AiMemoryService.extractCandidates("以后请用更短的段落回答！今天天气怎么样？");

        assertEquals(1, candidates.size());
        assertEquals("AGREEMENT", candidates.get(0).category());
        assertEquals("以后请用更短的段落回答", candidates.get(0).content());
    }

    @Test
    void shouldIgnoreOrdinaryConversation() {
        assertTrue(AiMemoryService.extractCandidates("帮我介绍一下 NOFRAME 的技术架构").isEmpty());
    }
}

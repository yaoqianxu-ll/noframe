package com.noframe.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.dto.AiAskMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.nio.file.Path;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * 验证显式选择技能时，技能指令会被注入到真正发给模型的 system prompt 中。
 */
class AiChatServiceSkillTest {

    @TempDir
    Path tempDir;

    @Test
    @SuppressWarnings("unchecked")
    void injectsSelectedSkillInstructionsIntoChatMessages() {
        AiConfigService configService = mock(AiConfigService.class);
        AiSearchService searchService = mock(AiSearchService.class);
        AiClient aiClient = mock(AiClient.class);
        AiConversationService conversationService = mock(AiConversationService.class);
        AiMemoryService memoryService = mock(AiMemoryService.class);
        AiSkillService skillService = new AiSkillService(tempDir.resolve("skills"), true);

        AiSettings settings = new AiSettings(
                true, "https://embed.example.com/v1", "test-key", "embedding-model", 1024,
                "https://chat.example.com/v1", "test-key", "chat-model", "reasoning-model", 5, 0.25D,
                "", "NOFRAME 数字分身", "站点作者的数字分身", "/avatar.png", "简介",
                "克制、清晰", "边界", "", false, 20);
        lenient().when(configService.settings()).thenReturn(settings);
        lenient().when(searchService.retrieveForChat(anyString(), any())).thenReturn(List.of());
        lenient().when(searchService.toResults(anyList(), anyString())).thenReturn(List.of());
        lenient().when(conversationService.startTurn(anyLong(), any(), anyString())).thenReturn(null);
        lenient().when(memoryService.promptMemories(anyLong(), anyInt())).thenReturn(List.of());

        doAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            java.util.function.Consumer<String> consumer = invocation.getArgument(4);
            consumer.accept("收到");
            return null;
        }).when(aiClient).streamChat(any(), anyString(), anyInt(), anyList(), any(), any());

        AiChatService service = new AiChatService(configService, searchService, aiClient,
                new ObjectMapper(), conversationService, memoryService, skillService,
                new AiRunCoordinator(3));
        ThreadPoolTaskExecutor inlineExecutor = new ThreadPoolTaskExecutor() {
            @Override
            public void execute(Runnable task) {
                task.run();
            }

            @Override
            public void execute(Runnable task, long startTimeout) {
                task.run();
            }
        };
        ReflectionTestUtils.setField(service, "aiExecutor", inlineExecutor);

        AiAskMetadata metadata = new AiAskMetadata();
        metadata.setSelectedSkill("writing-polish");
        metadata.setSkillQuery("帮我润色：今天天气很好");

        SseEmitter emitter = service.ask("帮我润色：今天天气很好", List.of(), null, 1L, metadata, false, "127.0.0.1");

        assertThat(emitter).isNotNull();
        ArgumentCaptor<List<Map<String, String>>> captor = ArgumentCaptor.forClass(List.class);
        verify(aiClient).streamChat(any(), anyString(), anyInt(), captor.capture(), any(), any());
        List<Map<String, String>> messages = captor.getValue();
        String system = messages.stream()
                .filter(message -> "system".equals(message.get("role")))
                .map(message -> message.get("content"))
                .findFirst()
                .orElse("");
        String user = messages.stream()
                .filter(message -> "user".equals(message.get("role")))
                .reduce((first, second) -> second)
                .map(message -> message.get("content"))
                .orElse("");

        assertThat(system).contains("writing-polish");
        assertThat(system).contains("保留原文事实");
        assertThat(user).contains("【本轮已启用技能");
        assertThat(user).contains("writing-polish");
        assertThat(user).contains("保留原文事实");
        assertThat(user).contains("今天天气很好");
    }

    @Test
    @SuppressWarnings("unchecked")
    void injectsInstalledSkillReferenceFilesIntoUserPrompt() throws Exception {
        AiConfigService configService = mock(AiConfigService.class);
        AiSearchService searchService = mock(AiSearchService.class);
        AiClient aiClient = mock(AiClient.class);
        AiConversationService conversationService = mock(AiConversationService.class);
        AiMemoryService memoryService = mock(AiMemoryService.class);
        AiSkillService skillService = new AiSkillService(tempDir.resolve("user-skills"), false);

        byte[] zip = skillZip();
        skillService.install(7L, "review-kit.zip", new ByteArrayInputStream(zip), zip.length);

        AiSettings settings = new AiSettings(
                true, "https://embed.example.com/v1", "test-key", "embedding-model", 1024,
                "https://chat.example.com/v1", "test-key", "chat-model", "reasoning-model", 5, 0.25D,
                "", "NOFRAME 数字分身", "站点作者的数字分身", "/avatar.png", "简介",
                "克制、清晰", "边界", "", false, 20);
        lenient().when(configService.settings()).thenReturn(settings);
        lenient().when(searchService.retrieveForChat(anyString(), any())).thenReturn(List.of());
        lenient().when(searchService.toResults(anyList(), anyString())).thenReturn(List.of());
        lenient().when(conversationService.startTurn(anyLong(), any(), anyString())).thenReturn(null);
        lenient().when(memoryService.promptMemories(anyLong(), anyInt())).thenReturn(List.of());
        doAnswer(invocation -> {
            java.util.function.Consumer<String> consumer = invocation.getArgument(4);
            consumer.accept("收到");
            return null;
        }).when(aiClient).streamChat(any(), anyString(), anyInt(), anyList(), any(), any());

        AiChatService service = new AiChatService(configService, searchService, aiClient,
                new ObjectMapper(), conversationService, memoryService, skillService,
                new AiRunCoordinator(3));
        ThreadPoolTaskExecutor inlineExecutor = new ThreadPoolTaskExecutor() {
            @Override
            public void execute(Runnable task) {
                task.run();
            }

            @Override
            public void execute(Runnable task, long startTimeout) {
                task.run();
            }
        };
        ReflectionTestUtils.setField(service, "aiExecutor", inlineExecutor);

        AiAskMetadata metadata = new AiAskMetadata();
        metadata.setSelectedSkill("review-kit");
        service.ask("帮我检查这段代码", List.of(), null, 7L, metadata, false, "127.0.0.1");

        ArgumentCaptor<List<Map<String, String>>> captor = ArgumentCaptor.forClass(List.class);
        verify(aiClient).streamChat(any(), anyString(), anyInt(), captor.capture(), any(), any());
        List<Map<String, String>> messages = captor.getValue();
        String user = messages.stream()
                .filter(message -> "user".equals(message.get("role")))
                .reduce((first, second) -> second)
                .map(message -> message.get("content"))
                .orElse("");

        assertThat(user).contains("review-kit");
        assertThat(user).contains("先列出风险点");
        assertThat(user).contains("参考文件：references/checklist.md");
        assertThat(user).contains("空指针与越权访问");
    }

    @Test
    void usesReasoningModelOnlyWhenThinkingEnabled() {
        Fixture fixture = new Fixture(tempDir.resolve("thinking-skills"));
        service(fixture).ask("问题A", List.of(), null, 1L, null, false, "127.0.0.1");
        service(fixture).ask("问题B", List.of(), null, 1L, null, true, "127.0.0.1");

        ArgumentCaptor<String> modelCaptor = ArgumentCaptor.forClass(String.class);
        verify(fixture.aiClient, org.mockito.Mockito.times(2))
                .streamChat(any(), modelCaptor.capture(), anyInt(), anyList(), any(), any());
        assertThat(modelCaptor.getAllValues()).containsExactly("chat-model", "reasoning-model");
    }

    @Test
    void fallsBackToFastModelWhenReasoningModelFailsBeforeAnswering() {
        Fixture fixture = new Fixture(tempDir.resolve("fallback-skills"));
        doAnswer(invocation -> {
            String model = invocation.getArgument(1);
            if ("reasoning-model".equals(model)) {
                throw new com.noframe.common.exception.BusinessException("AI 服务调用失败（HTTP 400）Model Not Exist");
            }
            java.util.function.Consumer<String> consumer = invocation.getArgument(4);
            consumer.accept("降级后的回答");
            return null;
        }).when(fixture.aiClient).streamChat(any(), anyString(), anyInt(), anyList(), any(), any());

        service(fixture).ask("问题", List.of(), null, 1L, null, true, "127.0.0.1");

        ArgumentCaptor<String> modelCaptor = ArgumentCaptor.forClass(String.class);
        verify(fixture.aiClient, org.mockito.Mockito.times(2))
                .streamChat(any(), modelCaptor.capture(), anyInt(), anyList(), any(), any());
        assertThat(modelCaptor.getAllValues()).containsExactly("reasoning-model", "chat-model");
    }

    private static final class Fixture {
        final AiClient aiClient = mock(AiClient.class);
        final AiChatService service;

        Fixture(Path root) {
            AiConfigService configService = mock(AiConfigService.class);
            AiSearchService searchService = mock(AiSearchService.class);
            AiConversationService conversationService = mock(AiConversationService.class);
            AiMemoryService memoryService = mock(AiMemoryService.class);
            AiSkillService skillService = new AiSkillService(root, false);
            AiSettings settings = new AiSettings(
                    true, "https://embed.example.com/v1", "test-key", "embedding-model", 1024,
                    "https://chat.example.com/v1", "test-key", "chat-model", "reasoning-model", 5, 0.25D,
                    "", "NOFRAME 数字分身", "站点作者的数字分身", "/avatar.png", "简介",
                    "克制、清晰", "边界", "", false, 20);
            lenient().when(configService.settings()).thenReturn(settings);
            lenient().when(searchService.retrieveForChat(anyString(), any())).thenReturn(List.of());
            lenient().when(searchService.toResults(anyList(), anyString())).thenReturn(List.of());
            lenient().when(conversationService.startTurn(anyLong(), any(), anyString())).thenReturn(null);
            lenient().when(memoryService.promptMemories(anyLong(), anyInt())).thenReturn(List.of());
            doAnswer(invocation -> {
                java.util.function.Consumer<String> consumer = invocation.getArgument(4);
                consumer.accept("收到");
                return null;
            }).when(aiClient).streamChat(any(), anyString(), anyInt(), anyList(), any(), any());
            this.service = new AiChatService(configService, searchService, aiClient,
                    new ObjectMapper(), conversationService, memoryService, skillService,
                    new AiRunCoordinator(3));
            ThreadPoolTaskExecutor inlineExecutor = new ThreadPoolTaskExecutor() {
                @Override
                public void execute(Runnable task) {
                    task.run();
                }

                @Override
                public void execute(Runnable task, long startTimeout) {
                    task.run();
                }
            };
            ReflectionTestUtils.setField(service, "aiExecutor", inlineExecutor);
        }
    }

    private AiChatService service(Fixture fixture) {
        return fixture.service;
    }

    private byte[] skillZip() throws Exception {
        String skill = """
                ---
                name: review-kit
                description: 带参考清单的审查技能
                keywords:
                  - 审查清单
                ---
                先列出风险点，再给出最小修改建议。
                """;
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("review-kit/SKILL.md", skill);
        entries.put("review-kit/references/checklist.md", "重点检查：空指针与越权访问。");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }
}

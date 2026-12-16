package com.noframe.ai.service;

import com.noframe.ai.dto.AiAskMetadata;
import com.noframe.ai.vo.AiSkillShortcutVO;
import com.noframe.ai.vo.AiSkillVO;
import com.noframe.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiSkillServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void installsListsMatchesAndDeletesOnlyOwnSkills() throws Exception {
        AiSkillService service = new AiSkillService(tempDir.resolve("skills"), false);
        byte[] markdown = markdown(
                "refactor-helper",
                "梳理代码结构并给出低风险重构步骤",
                List.of("代码重构", "重构建议"),
                "先确认行为边界，再给出最小改动步骤。"
        );

        AiSkillVO installed = install(service, 1L, "refactor.md", markdown);

        assertThat(installed.getName()).isEqualTo("refactor-helper");
        assertThat(installed.getScope()).isEqualTo("user");
        assertThat(installed.isDeletable()).isTrue();
        assertThat(service.list(1L)).extracting(AiSkillVO::getName).containsExactly("refactor-helper");
        assertThat(service.list(2L)).isEmpty();
        assertThat(service.list(null)).isEmpty();

        List<AiSkillShortcutVO> shortcuts = service.shortcuts(1L, "重构", 10);
        assertThat(shortcuts).hasSize(1);
        assertThat(shortcuts.get(0).getCommand()).isEqualTo("/refactor-helper");
        assertThat(shortcuts.get(0).isInstalled()).isTrue();
        assertThat(service.promptFor(1L))
                .contains("refactor-helper")
                .doesNotContain("先确认行为边界");

        AiSkillService.SkillContext slash = service.contextForRequest(1L, "/refactor-helper 帮我看看", null);
        assertThat(slash.skillName()).isEqualTo("refactor-helper");
        assertThat(slash.retrievalEnabled()).isFalse();
        assertThat(slash.effectiveQuestion()).isEqualTo("帮我看看");
        assertThat(slash.prompt()).contains("先确认行为边界");

        AiSkillService.SkillContext natural = service.contextForRequest(1L, "请帮我做一次代码重构", null);
        assertThat(natural.skillName()).isEqualTo("refactor-helper");
        assertThat(natural.effectiveQuestion()).isEqualTo("请帮我做一次代码重构");

        AiAskMetadata metadata = new AiAskMetadata();
        metadata.setSelectedSkill("refactor-helper");
        metadata.setSkillQuery("检查这个服务");
        AiSkillService.SkillContext explicit = service.contextForRequest(
                1L, "检查这个服务", metadata);
        assertThat(explicit.skillName()).isEqualTo("refactor-helper");

        assertThat(service.contextForRequest(2L, "请帮我做一次代码重构", null).skillName()).isEmpty();
        assertThatThrownBy(() -> service.delete(2L, "refactor-helper"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("个人技能不存在");

        service.delete(1L, "refactor-helper");
        assertThat(service.list(1L)).isEmpty();
    }

    @Test
    void installsZipWithResources() throws Exception {
        AiSkillService service = new AiSkillService(tempDir.resolve("skills"), false);
        byte[] zip = zip(Map.of(
                "bundle/SKILL.md", text(markdown(
                        "zip-skill", "ZIP 中携带参考资料", List.of("资料包"), "阅读参考文件后整理答案。")),
                "bundle/reference/guide.md", "参考资料"
        ));

        AiSkillVO installed = install(service, 7L, "bundle.zip", zip);

        assertThat(installed.getName()).isEqualTo("zip-skill");
        assertThat(installed.getResourceCount()).isEqualTo(1);
        assertThat(service.shortcuts(7L, "资料包", 10))
                .extracting(AiSkillShortcutVO::getName)
                .containsExactly("zip-skill");
    }

    @Test
    void rejectsUnsafeZipPathsAndMultipleSkillRoots() throws Exception {
        AiSkillService service = new AiSkillService(tempDir.resolve("skills"), false);
        byte[] zipSlip = zip(Map.of(
                "bundle/../../escape.txt", "escaped",
                "bundle/SKILL.md", text(markdown("escape-skill", "路径越界", List.of(), "内容"))
        ));

        assertThatThrownBy(() -> install(service, 1L, "escape.zip", zipSlip))
                .isInstanceOf(BusinessException.class);
        assertThat(tempDir.resolve("escape.txt")).doesNotExist();
        assertThat(tempDir.resolve("skills").resolve("escape.txt")).doesNotExist();

        byte[] foreignFile = zip(Map.of(
                "bundle/SKILL.md", text(markdown("foreign-skill", "包含目录外文件", List.of(), "内容")),
                "other.txt", "foreign"
        ));
        assertThatThrownBy(() -> install(service, 1L, "foreign.zip", foreignFile))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只能包含一个技能目录");

        byte[] twoSkills = zip(Map.of(
                "one/SKILL.md", text(markdown("skill-one", "第一个技能", List.of(), "内容")),
                "two/SKILL.md", text(markdown("skill-two", "第二个技能", List.of(), "内容"))
        ));
        assertThatThrownBy(() -> install(service, 1L, "two.zip", twoSkills))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("只能包含一个 SKILL.md");
    }

    @Test
    void keepsBuiltInSkillsReadOnlyAndValidatesMetadata() throws Exception {
        AiSkillService service = new AiSkillService(tempDir.resolve("system-skills"), true);

        List<AiSkillVO> visible = service.list(null);
        assertThat(visible).extracting(AiSkillVO::getName).contains("site-search", "writing-polish", "code-review");
        assertThat(visible).allSatisfy(skill -> {
            assertThat(skill.getScope()).isEqualTo("system");
            assertThat(skill.isDeletable()).isFalse();
        });
        assertThat(service.promptFor(null)).contains("系统安全");
        assertThat(service.contextForRequest(null, "/code-review", null).retrievalEnabled()).isFalse();
        assertThat(service.contextForRequest(null, "/site-search 技术栈", null).retrievalEnabled()).isTrue();

        byte[] systemName = markdown("site-search", "尝试覆盖系统技能", List.of(), "内容");
        assertThatThrownBy(() -> install(service, 1L, "site.md", systemName))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不能覆盖系统技能");
        assertThatThrownBy(() -> service.delete(1L, "site-search"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("个人技能不存在");

        byte[] invalidName = markdown("Bad Name", "非法名称", List.of(), "内容");
        assertThatThrownBy(() -> install(service, 1L, "bad.md", invalidName))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("技能名称");
    }

    @Test
    void boundsSkillInstructionsBeforePromptInjection() throws Exception {
        AiSkillService service = new AiSkillService(tempDir.resolve("prompt-skills"), false);
        String longBody = "规则".repeat(6000);
        byte[] markdown = markdown("long-skill", "很长的技能说明", List.of(), longBody);
        install(service, 1L, "long.md", markdown);

        AiSkillService.SkillContext context = service.contextForRequest(1L, "/long-skill", null);

        assertThat(context.skillName()).isEqualTo("long-skill");
        assertThat(context.prompt()).contains("[技能内容已按上下文配额截断]");
        assertThat(context.prompt().length()).isLessThanOrEqualTo(24_000);
    }

    @Test
    void allowsSkillToOptIntoKnowledgeRetrieval() throws Exception {
        AiSkillService service = new AiSkillService(tempDir.resolve("retrieval-skills"), false);
        byte[] markdown = """
                ---
                name: site-aware
                description: 基于站内资料回答
                retrieval: true
                ---
                先阅读站内资料，再给出带引用的回答。
                """.getBytes(StandardCharsets.UTF_8);
        install(service, 1L, "site-aware.md", markdown);

        assertThat(service.contextForRequest(1L, "/site-aware 技术栈", null).retrievalEnabled()).isTrue();
    }

    private AiSkillVO install(AiSkillService service, Long userId, String filename, byte[] content)
            throws Exception {
        try (ByteArrayInputStream input = new ByteArrayInputStream(content)) {
            return service.install(userId, filename, input, content.length);
        }
    }

    private byte[] markdown(String name, String description, List<String> keywords, String body) {
        StringBuilder markdown = new StringBuilder();
        markdown.append("---\n")
                .append("name: ").append(name).append('\n')
                .append("description: ").append(description).append('\n');
        if (!keywords.isEmpty()) {
            markdown.append("keywords:\n");
            for (String keyword : keywords) {
                markdown.append("  - ").append(keyword).append('\n');
            }
        }
        markdown.append("---\n").append(body);
        return markdown.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] zip(Map<String, String> entries) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> entry : new LinkedHashMap<>(entries).entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }

    private String text(byte[] content) {
        return new String(content, StandardCharsets.UTF_8);
    }
}

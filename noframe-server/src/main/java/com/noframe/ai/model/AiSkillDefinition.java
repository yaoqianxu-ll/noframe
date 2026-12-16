package com.noframe.ai.model;

import java.time.Instant;
import java.util.List;

/**
 * 运行期解析后的 AI 技能定义。资源文件保留在磁盘，这里只携带提示词所需元数据与 SKILL.md 正文。
 */
public record AiSkillDefinition(
        String name,
        String description,
        String content,
        List<String> aliases,
        List<String> keywords,
        boolean retrievalEnabled,
        String scope,
        Instant installedAt,
        int resourceCount
) {

    public AiSkillDefinition {
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
    }
}

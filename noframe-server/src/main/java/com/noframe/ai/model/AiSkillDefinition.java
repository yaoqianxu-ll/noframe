package com.noframe.ai.model;

import java.time.Instant;
import java.util.List;
import java.nio.file.Path;

/**
 * 运行期解析后的 AI 技能定义。资源文件保留在磁盘，目录指针仅用于在技能被选中时按配额读取参考文件。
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
        int resourceCount,
        Path directory
) {

    public AiSkillDefinition {
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
    }
}

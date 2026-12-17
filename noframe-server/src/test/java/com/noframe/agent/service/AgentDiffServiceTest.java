package com.noframe.agent.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentDiffServiceTest {

    private final AgentDiffService diffService = new AgentDiffService();

    @Test
    void diffReturnsEqualLinesWithoutChanges() {
        AgentDiffService.DiffResult result = diffService.diff("第一行\n第二行", "第一行\n第二行");

        assertEquals(0, result.added());
        assertEquals(0, result.removed());
        assertFalse(result.truncated());
        assertTrue(result.lines().stream().allMatch(line -> "equal".equals(line.type())));
    }

    @Test
    void diffCountsAddedAndRemovedLines() {
        AgentDiffService.DiffResult result = diffService.diff(
                "# 旧标题\n原有内容\n重复行",
                "# 新标题\n新内容\n重复行\n新增行");

        assertEquals(3, result.added());
        assertEquals(2, result.removed());
        List<String> types = result.lines().stream().map(AgentDiffService.DiffLine::type).toList();
        assertTrue(types.contains("add"));
        assertTrue(types.contains("remove"));
        assertTrue(types.contains("equal"));
    }

    @Test
    void diffHandlesEmptyBefore() {
        AgentDiffService.DiffResult result = diffService.diff("", "第一行\n第二行");

        assertEquals(2, result.added());
        assertEquals(0, result.removed());
    }

    @Test
    void hashIsStableAndChangesWithContent() {
        String first = diffService.hash("标题", "正文");
        String second = diffService.hash("标题", "正文");
        String changed = diffService.hash("标题", "新的正文");

        assertEquals(first, second);
        assertNotEquals(first, changed);
        assertEquals(64, first.length());
    }
}

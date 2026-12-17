package com.noframe.ai.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Markdown 语义切片测试。
 */
class MarkdownChunkerTest {

    @Test
    void shouldTrackHeadingPath() {
        List<MarkdownChunker.Chunk> chunks = MarkdownChunker.chunk("""
                ## 第一节

                第一段内容，足够长一些用于通过最小长度限制。

                ### 子节

                第二段内容，也足够长一些用于通过最小长度限制。
                """);
        assertEquals(2, chunks.size());
        assertEquals("第一节", chunks.get(0).heading());
        assertEquals("第一节 / 子节", chunks.get(1).heading());
        assertTrue(chunks.get(0).content().contains("第一段内容"));
        assertTrue(chunks.get(1).content().contains("第二段内容"));
    }

    @Test
    void shouldIgnoreHeadingsInsideCodeFence() {
        List<MarkdownChunker.Chunk> chunks = MarkdownChunker.chunk("""
                ## 真正的小节

                正文内容，足够长一些用于通过最小长度限制。

                ```md
                ## 这行不是标题
                代码块内容
                ```
                """);
        assertEquals(1, chunks.size());
        assertEquals("真正的小节", chunks.get(0).heading());
        assertTrue(chunks.get(0).content().contains("## 这行不是标题"));
    }

    @Test
    void shouldSplitLongContent() {
        String content = "## 长文\n\n" + "这是一段很长的正文内容。".repeat(120);
        List<MarkdownChunker.Chunk> chunks = MarkdownChunker.chunk(content);
        assertTrue(chunks.size() > 1);
        assertTrue(chunks.stream().allMatch(chunk -> chunk.content().length() <= 560));
    }
}

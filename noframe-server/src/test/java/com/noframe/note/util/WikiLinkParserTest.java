package com.noframe.note.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 笔记 wiki 链接解析测试。
 */
class WikiLinkParserTest {

    @Test
    void shouldParseSlugHeadingAndAlias() {
        List<WikiLinkParser.ParsedLink> links = WikiLinkParser.parse(
                "先看 [[spring-transaction|事务笔记]]，再看 [[redis-cache#持久化]]。");
        assertEquals(2, links.size());
        assertEquals("spring-transaction", links.get(0).rawTarget());
        assertEquals("事务笔记", links.get(0).alias());
        assertEquals("", links.get(0).heading());
        assertEquals("redis-cache", links.get(1).rawTarget());
        assertEquals("持久化", links.get(1).heading());
        assertEquals("", links.get(1).alias());
    }

    @Test
    void shouldIgnoreLinksInCodeBlocksAndInlineCode() {
        String markdown = """
                正常引用 [[real-note]]

                ```md
                [[fenced-note]]
                ```

                行内代码 `[[inline-note]]` 不算。

                ~~~md
                [[tilde-note]]
                ~~~
                """;
        List<WikiLinkParser.ParsedLink> links = WikiLinkParser.parse(markdown);
        assertEquals(1, links.size());
        assertEquals("real-note", links.get(0).rawTarget());
    }

    @Test
    void shouldSkipEmptyTargetAndCaptureContext() {
        List<WikiLinkParser.ParsedLink> links = WikiLinkParser.parse("前文内容 [[ ]] 后文 [[ |别名]]");
        assertTrue(links.isEmpty());

        List<WikiLinkParser.ParsedLink> withContext = WikiLinkParser.parse("这是前面的句子。[[目标笔记]] 这是后面的句子。");
        assertEquals(1, withContext.size());
        assertEquals("目标笔记", withContext.get(0).rawTarget());
        assertTrue(withContext.get(0).context().contains("这是前面的句子"));
        assertTrue(withContext.get(0).context().contains("这是后面的句子"));
    }
}

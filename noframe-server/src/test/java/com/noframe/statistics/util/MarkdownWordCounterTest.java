package com.noframe.statistics.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Markdown 字词统计测试。
 */
class MarkdownWordCounterTest {

    @Test
    void shouldCountChineseCharactersAndLatinWords() {
        assertEquals(6, MarkdownWordCounter.count("你好世界 hello world"));
        assertEquals(5, MarkdownWordCounter.count("Vue 3 与 Spring Boot"));
    }

    @Test
    void shouldIgnoreCodeBlocksAndInlineCode() {
        String markdown = """
                正文内容
                `inline code`
                ```java
                int code = 1;
                ```
                ~~~
                more code
                ~~~
                结尾
                """;
        assertEquals(6, MarkdownWordCounter.count(markdown));
    }

    @Test
    void shouldKeepLinkTextAndSkipUrls() {
        assertEquals(4, MarkdownWordCounter.count("查看 [文档](https://example.com/a/b)"));
        assertEquals(2, MarkdownWordCounter.count("![封面图](https://example.com/cover.png) 正文"));
    }
}

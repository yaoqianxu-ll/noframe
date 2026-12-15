package com.noframe.ai.util;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 将 Markdown 按标题与长度切分为语义检索片段。
 */
public final class MarkdownChunker {

    private static final int MAX_CHARS = 560;
    private static final int MIN_CHARS = 12;
    private static final int MAX_CHUNKS_PER_DOCUMENT = 200;

    private MarkdownChunker() {
    }

    public record Chunk(String heading, String content) {
    }

    public static List<Chunk> chunk(String markdown) {
        if (!StringUtils.hasText(markdown)) {
            return List.of();
        }
        List<Chunk> chunks = new ArrayList<>();
        StringBuilder buffer = new StringBuilder();
        List<String> headingPath = new ArrayList<>();
        boolean inFence = false;

        String[] lines = markdown.replace("\r\n", "\n").split("\n", -1);
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                inFence = !inFence;
                buffer.append(line).append('\n');
                if (buffer.length() >= MAX_CHARS) {
                    flush(buffer, headingPath, chunks);
                }
                continue;
            }
            if (!inFence && (trimmed.startsWith("## ") || trimmed.startsWith("### "))) {
                flush(buffer, headingPath, chunks);
                int level = trimmed.startsWith("### ") ? 3 : 2;
                String heading = trimmed.substring(level).trim();
                if (level == 2) {
                    headingPath.clear();
                } else if (headingPath.size() > 1) {
                    headingPath.subList(1, headingPath.size()).clear();
                }
                if (StringUtils.hasText(heading)) {
                    headingPath.add(heading);
                }
                continue;
            }
            buffer.append(line).append('\n');
            if (buffer.length() >= MAX_CHARS) {
                flush(buffer, headingPath, chunks);
            }
            if (chunks.size() >= MAX_CHUNKS_PER_DOCUMENT) {
                break;
            }
        }
        flush(buffer, headingPath, chunks);
        return chunks.size() > MAX_CHUNKS_PER_DOCUMENT
                ? chunks.subList(0, MAX_CHUNKS_PER_DOCUMENT)
                : chunks;
    }

    private static void flush(StringBuilder buffer, List<String> headingPath, List<Chunk> chunks) {
        String text = buffer.toString().trim();
        buffer.setLength(0);
        if (text.isEmpty()) {
            return;
        }
        String heading = headingPath.isEmpty() ? "" : String.join(" / ", headingPath);
        while (!text.isEmpty()) {
            String piece;
            if (text.length() <= MAX_CHARS) {
                piece = text;
                text = "";
            } else {
                int cut = findBreak(text, MAX_CHARS);
                piece = text.substring(0, cut).trim();
                text = text.substring(cut).trim();
            }
            if (piece.length() >= MIN_CHARS) {
                chunks.add(new Chunk(heading, piece));
            }
        }
    }

    private static int findBreak(String text, int limit) {
        int floor = limit / 2;
        int paragraph = text.lastIndexOf("\n\n", limit);
        if (paragraph >= floor) {
            return paragraph;
        }
        int newline = text.lastIndexOf('\n', limit);
        if (newline >= floor) {
            return newline;
        }
        for (int i = limit; i >= floor; i--) {
            char c = text.charAt(i - 1);
            if (c == '。' || c == '！' || c == '？' || c == '；'
                    || c == '.' || c == '!' || c == '?' || c == ';') {
                return i;
            }
        }
        return limit;
    }
}

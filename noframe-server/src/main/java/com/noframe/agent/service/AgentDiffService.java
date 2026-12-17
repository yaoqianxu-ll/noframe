package com.noframe.agent.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * 预览用的行级文本 diff 与内容基线哈希。
 */
@Service
public class AgentDiffService {

    private static final int MAX_DIFF_LINES = 500;
    private static final int MAX_DISPLAY_LINES = 700;
    private static final int MAX_LINE_LENGTH = 240;

    public DiffResult diff(String before, String after) {
        List<String> left = splitLines(before);
        List<String> right = splitLines(after);
        boolean truncated = left.size() > MAX_DIFF_LINES || right.size() > MAX_DIFF_LINES;
        if (truncated) {
            left = new ArrayList<>(left.subList(0, Math.min(left.size(), MAX_DIFF_LINES)));
            right = new ArrayList<>(right.subList(0, Math.min(right.size(), MAX_DIFF_LINES)));
        }
        int[][] lcs = new int[left.size() + 1][right.size() + 1];
        for (int i = left.size() - 1; i >= 0; i--) {
            for (int j = right.size() - 1; j >= 0; j--) {
                lcs[i][j] = left.get(i).equals(right.get(j))
                        ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }
        List<DiffLine> lines = new ArrayList<>();
        int added = 0;
        int removed = 0;
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size() && lines.size() < MAX_DISPLAY_LINES) {
            if (left.get(i).equals(right.get(j))) {
                lines.add(new DiffLine("equal", clip(left.get(i)), i + 1, j + 1));
                i++;
                j++;
            } else if (lcs[i + 1][j] >= lcs[i][j + 1]) {
                lines.add(new DiffLine("remove", clip(left.get(i)), i + 1, null));
                removed++;
                i++;
            } else {
                lines.add(new DiffLine("add", clip(right.get(j)), null, j + 1));
                added++;
                j++;
            }
        }
        while (i < left.size() && lines.size() < MAX_DISPLAY_LINES) {
            lines.add(new DiffLine("remove", clip(left.get(i)), i + 1, null));
            removed++;
            i++;
        }
        while (j < right.size() && lines.size() < MAX_DISPLAY_LINES) {
            lines.add(new DiffLine("add", clip(right.get(j)), null, j + 1));
            added++;
            j++;
        }
        boolean displayTruncated = i < left.size() || j < right.size();
        return new DiffResult(lines, added, removed, truncated || displayTruncated);
    }

    public String hash(String... parts) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder builder = new StringBuilder();
            for (String part : parts) {
                builder.append(part == null ? "" : part).append('\u0000');
            }
            return HexFormat.of().formatHex(digest.digest(builder.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private List<String> splitLines(String text) {
        if (text == null || text.isEmpty()) {
            return new ArrayList<>();
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] parts = normalized.split("\n", -1);
        List<String> lines = new ArrayList<>(parts.length);
        for (String part : parts) {
            lines.add(part);
        }
        return lines;
    }

    private String clip(String line) {
        if (line.length() <= MAX_LINE_LENGTH) {
            return line;
        }
        return line.substring(0, MAX_LINE_LENGTH) + "…";
    }

    public record DiffLine(String type, String text, Integer oldLine, Integer newLine) {
    }

    public record DiffResult(List<DiffLine> lines, int added, int removed, boolean truncated) {
    }
}

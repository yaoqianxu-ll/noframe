package com.noframe.og;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 文章分享图渲染：纯 Java2D 绘制 1200x630 的 PNG，风格对齐站点（深色底 + 酸绿点缀）。
 * 无任何 Spring 依赖，可直接 new 出来做单元测试。
 */
@Component
public class OgImageService {

    public static final int WIDTH = 1200;
    public static final int HEIGHT = 630;

    /** 候选字体族：按顺序取第一个「已安装且能显示中文」的，找不到退回逻辑字体 SansSerif。 */
    private static final String[] FONT_CANDIDATES = {
            "Noto Sans CJK SC",
            "Noto Sans CJK JP",
            "Noto Sans SC",
            "Source Han Sans SC",
            "WenQuanYi Zen Hei",
            "PingFang SC",
            "Hiragino Sans GB",
            "Microsoft YaHei",
            "Heiti SC",
            "Arial Unicode MS"
    };

    private static final String DEFAULT_SITE_NAME = "NOFRAME";

    private static final Color BACKGROUND_TOP = new Color(0x14, 0x18, 0x1A);
    private static final Color BACKGROUND_BOTTOM = new Color(0x0A, 0x0C, 0x0D);
    private static final Color ACCENT = new Color(0xD4, 0xFF, 0x3F);
    private static final Color TITLE_COLOR = new Color(0xF2, 0xF5, 0xF2);
    private static final Color SUMMARY_COLOR = new Color(0xA5, 0xAF, 0xAB);
    private static final Color MUTED_COLOR = new Color(0x84, 0x90, 0x8B);
    private static final Color DIVIDER_COLOR = new Color(255, 255, 255, 28);

    private static final int PADDING_X = 72;
    private static final int ACCENT_BAR_Y = 72;
    private static final int CONTENT_TOP = 136;
    private static final int CONTENT_BOTTOM = 484;
    private static final int FOOTER_LINE_Y = 512;
    private static final int FOOTER_BASELINE_Y = 566;

    private static final int MAX_TITLE_LINES = 3;
    private static final int MAX_SUMMARY_LINES = 2;
    private static final float MAX_TITLE_SIZE = 60f;
    private static final float MIN_TITLE_SIZE = 36f;
    private static final float SUMMARY_SIZE = 26f;
    private static final int SUMMARY_GAP = 26;

    private static final String ELLIPSIS = "…";

    /** 解析一次的字体族，null 表示使用逻辑字体 SansSerif。 */
    private static final String RESOLVED_FAMILY = resolveFamily();

    /**
     * 渲染分享图。
     *
     * @param request 文本内容
     * @return PNG 字节
     */
    public byte[] render(OgImageRequest request) {
        BufferedImage image = draw(request == null ? OgImageRequest.EMPTY : request);
        ByteArrayOutputStream out = new ByteArrayOutputStream(64 * 1024);
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new IllegalStateException("生成 OG 分享图失败", e);
        }
        return out.toByteArray();
    }

    private BufferedImage draw(OgImageRequest request) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            applyHints(g);
            drawBackground(g);
            drawAccentBar(g);
            drawBody(g, request);
            drawFooter(g, request);
        } finally {
            g.dispose();
        }
        return image;
    }

    private void applyHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private void drawBackground(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, BACKGROUND_TOP, WIDTH, HEIGHT, BACKGROUND_BOTTOM));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // 右上角酸绿光晕，避免纯色底显得板
        Color glow = new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 30);
        Color transparent = new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 0);
        g.setPaint(new RadialGradientPaint(new Point2D.Float(WIDTH - 120f, 30f), 620f,
                new float[]{0f, 1f}, new Color[]{glow, transparent}));
        g.fillRect(0, 0, WIDTH, HEIGHT);
    }

    private void drawAccentBar(Graphics2D g) {
        g.setColor(ACCENT);
        g.fill(new RoundRectangle2D.Float(PADDING_X, ACCENT_BAR_Y, 76, 10, 10, 10));
    }

    private void drawBody(Graphics2D g, OgImageRequest request) {
        int maxWidth = WIDTH - PADDING_X * 2;
        String title = clean(request.title());
        if (title.isEmpty()) {
            title = clean(request.siteName()).isEmpty() ? DEFAULT_SITE_NAME : clean(request.siteName());
        }

        Font summaryFont = font(Font.PLAIN, SUMMARY_SIZE);
        g.setFont(summaryFont);
        FontMetrics summaryMetrics = g.getFontMetrics();
        List<String> summaryLines = wrap(clean(request.summary()), summaryMetrics, maxWidth, MAX_SUMMARY_LINES);
        int summaryLineHeight = Math.round(SUMMARY_SIZE * 1.55f);
        int summaryHeight = blockHeight(summaryLines.size(), summaryLineHeight, summaryMetrics);

        int available = CONTENT_BOTTOM - CONTENT_TOP;
        int gap = summaryLines.isEmpty() ? 0 : SUMMARY_GAP;

        // 标题从最大字号开始逐档收敛，保证最多三行 + 摘要两行始终落在内容区内
        Font titleFont;
        FontMetrics titleMetrics;
        List<String> titleLines;
        int titleLineHeight;
        int titleHeight;
        float titleSize = MAX_TITLE_SIZE;
        while (true) {
            titleFont = font(Font.BOLD, titleSize);
            g.setFont(titleFont);
            titleMetrics = g.getFontMetrics();
            titleLines = wrap(title, titleMetrics, maxWidth, MAX_TITLE_LINES);
            titleLineHeight = Math.round(titleSize * 1.3f);
            titleHeight = blockHeight(titleLines.size(), titleLineHeight, titleMetrics);
            if (titleSize <= MIN_TITLE_SIZE || titleHeight + gap + summaryHeight <= available) {
                break;
            }
            titleSize -= 4f;
        }

        int total = titleHeight + gap + summaryHeight;
        int top = CONTENT_TOP + Math.max(0, (available - total) / 2);

        g.setFont(titleFont);
        g.setColor(TITLE_COLOR);
        int baseline = top + titleMetrics.getAscent();
        for (String line : titleLines) {
            g.drawString(line, PADDING_X, baseline);
            baseline += titleLineHeight;
        }

        if (!summaryLines.isEmpty()) {
            g.setFont(summaryFont);
            g.setColor(SUMMARY_COLOR);
            int summaryBaseline = top + titleHeight + gap + summaryMetrics.getAscent();
            for (String line : summaryLines) {
                g.drawString(line, PADDING_X, summaryBaseline);
                summaryBaseline += summaryLineHeight;
            }
        }
    }

    private void drawFooter(Graphics2D g, OgImageRequest request) {
        g.setColor(DIVIDER_COLOR);
        g.setStroke(new BasicStroke(1f));
        g.drawLine(PADDING_X, FOOTER_LINE_Y, WIDTH - PADDING_X, FOOTER_LINE_Y);

        int rightEdge = WIDTH - PADDING_X;

        String category = clean(request.category());
        if (!category.isEmpty()) {
            Font chipFont = font(Font.PLAIN, 22f);
            g.setFont(chipFont);
            FontMetrics chipMetrics = g.getFontMetrics();
            String label = ellipsize(category, chipMetrics, 300);
            int chipHeight = 48;
            int chipWidth = chipMetrics.stringWidth(label) + 44;
            int chipX = rightEdge - chipWidth;
            int chipY = FOOTER_BASELINE_Y
                    - Math.round((chipHeight + chipMetrics.getAscent() - chipMetrics.getDescent()) / 2f);
            g.setColor(new Color(ACCENT.getRed(), ACCENT.getGreen(), ACCENT.getBlue(), 30));
            g.fill(new RoundRectangle2D.Float(chipX, chipY, chipWidth, chipHeight, chipHeight, chipHeight));
            g.setColor(ACCENT);
            g.drawString(label, chipX + 22, FOOTER_BASELINE_Y);
            rightEdge = chipX - 28;
        }

        String siteName = clean(request.siteName()).isEmpty() ? DEFAULT_SITE_NAME : clean(request.siteName());
        Font brandFont = font(Font.BOLD, 24f);
        g.setFont(brandFont);
        FontMetrics brandMetrics = g.getFontMetrics();
        String brand = ellipsize(siteName, brandMetrics, 320);
        g.setColor(ACCENT);
        g.drawString(brand, PADDING_X, FOOTER_BASELINE_Y);

        String meta = joinMeta(request.author(), request.date());
        Font metaFont = font(Font.PLAIN, 24f);
        g.setFont(metaFont);
        FontMetrics metaMetrics = g.getFontMetrics();

        int dotX = PADDING_X + brandMetrics.stringWidth(brand) + 18;
        if (meta.isEmpty()) {
            return;
        }
        int metaX = dotX + metaMetrics.stringWidth("·") + 18;
        int available = rightEdge - metaX;
        if (available <= 48) {
            return;
        }
        g.setColor(MUTED_COLOR);
        g.drawString("·", dotX, FOOTER_BASELINE_Y);
        g.drawString(ellipsize(meta, metaMetrics, available), metaX, FOOTER_BASELINE_Y);
    }

    private static String joinMeta(String author, String date) {
        List<String> parts = new ArrayList<>(2);
        String authorText = clean(author);
        String dateText = clean(date);
        if (!authorText.isEmpty()) {
            parts.add(authorText);
        }
        if (!dateText.isEmpty()) {
            parts.add(dateText);
        }
        return String.join(" · ", parts);
    }

    /** 文本块实际占用的高度：首行含 ascent，末行含 descent。 */
    private static int blockHeight(int lineCount, int lineHeight, FontMetrics metrics) {
        if (lineCount <= 0) {
            return 0;
        }
        return (lineCount - 1) * lineHeight + metrics.getAscent() + metrics.getDescent();
    }

    private static Font font(int style, float size) {
        String family = RESOLVED_FAMILY == null ? Font.SANS_SERIF : RESOLVED_FAMILY;
        return new Font(family, style, 1).deriveFont(size);
    }

    private static String resolveFamily() {
        Set<String> installed = new LinkedHashSet<>();
        try {
            GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
            installed.addAll(Arrays.asList(env.getAvailableFontFamilyNames()));
            installed.addAll(Arrays.asList(env.getAvailableFontFamilyNames(Locale.ENGLISH)));
            installed.addAll(Arrays.asList(env.getAvailableFontFamilyNames(Locale.ROOT)));
        } catch (Throwable ignored) {
            // headless 精简镜像取不到字体列表时，直接退回逻辑字体
            return null;
        }
        for (String candidate : FONT_CANDIDATES) {
            if (!containsIgnoreCase(installed, candidate)) {
                continue;
            }
            Font font = new Font(candidate, Font.PLAIN, 12);
            if (font.canDisplay('中')) {
                return font.getFamily();
            }
        }
        return null;
    }

    private static boolean containsIgnoreCase(Set<String> names, String target) {
        for (String name : names) {
            if (name.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private static String clean(String value) {
        return value == null ? "" : value.replaceAll("\\s+", " ").strip();
    }

    /** 贪心折行：中文按字断行，英文按词断行，超出 maxLines 时末行加省略号。 */
    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth, int maxLines) {
        List<String> lines = new ArrayList<>();
        if (text.isEmpty() || maxLines <= 0) {
            return lines;
        }
        for (String paragraph : text.split("\r?\n")) {
            if (lines.size() > maxLines) {
                break;
            }
            lines.addAll(wrapParagraph(paragraph, metrics, maxWidth));
        }
        if (lines.size() > maxLines) {
            List<String> limited = new ArrayList<>(lines.subList(0, maxLines));
            limited.set(maxLines - 1, ellipsizeForced(limited.get(maxLines - 1), metrics, maxWidth));
            return limited;
        }
        return lines;
    }

    private static List<String> wrapParagraph(String paragraph, FontMetrics metrics, int maxWidth) {
        List<String> result = new ArrayList<>();
        String text = paragraph.strip();
        if (text.isEmpty()) {
            return result;
        }
        StringBuilder line = new StringBuilder();
        List<String> tokens = tokenize(text);
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            if (line.length() > 0 && metrics.stringWidth(line + token) <= maxWidth) {
                line.append(token);
                continue;
            }
            if (line.length() > 0 && isNoLineStart(token)) {
                // 避头尾：标点不另起一行，宁可让上一行多出半个字宽
                result.add((line + token).stripTrailing());
                line.setLength(0);
                continue;
            }
            if (line.length() > 0) {
                result.add(line.toString().stripTrailing());
                line.setLength(0);
            }
            if (token.isBlank()) {
                continue;
            }
            if (metrics.stringWidth(token) <= maxWidth) {
                line.append(token);
                continue;
            }
            for (char c : token.toCharArray()) {
                if (line.length() > 0 && metrics.stringWidth(line.toString() + c) > maxWidth) {
                    result.add(line.toString());
                    line.setLength(0);
                }
                line.append(c);
            }
        }
        if (line.length() > 0) {
            result.add(line.toString().stripTrailing());
        }
        return result;
    }

    /** 不能出现在行首的标点（中文避头尾的简化版本）。 */
    private static boolean isNoLineStart(String token) {
        if (token.length() != 1) {
            return false;
        }
        return "，。、；：！？）》」』】…’”%,.;:!?)]}".indexOf(token.charAt(0)) >= 0;
    }

    /** 中文等全角字符单字成词，西文按连续非空白字符合成一个词。 */
    private static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t') {
                flushWord(tokens, word);
                tokens.add(" ");
            } else if (isWideChar(c)) {
                flushWord(tokens, word);
                tokens.add(String.valueOf(c));
            } else {
                word.append(c);
            }
        }
        flushWord(tokens, word);
        return tokens;
    }

    private static void flushWord(List<String> tokens, StringBuilder word) {
        if (word.length() > 0) {
            tokens.add(word.toString());
            word.setLength(0);
        }
    }

    private static boolean isWideChar(char c) {
        return c >= 0x1100 && (c <= 0x115F
                || (c >= 0x2E80 && c <= 0xA4CF)
                || (c >= 0xAC00 && c <= 0xD7A3)
                || (c >= 0xF900 && c <= 0xFAFF)
                || (c >= 0xFE30 && c <= 0xFE6F)
                || (c >= 0xFF00 && c <= 0xFF60)
                || (c >= 0xFFE0 && c <= 0xFFE6));
    }

    /** 超宽文本截断并以省略号收尾。 */
    private static String ellipsize(String text, FontMetrics metrics, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (metrics.stringWidth(text) <= maxWidth) {
            return text;
        }
        return trimWithEllipsis(text, metrics, maxWidth);
    }

    /** 后面还有内容时的截断：即使整行放得下也补上省略号。 */
    private static String ellipsizeForced(String text, FontMetrics metrics, int maxWidth) {
        if (text == null || text.isEmpty()) {
            return ELLIPSIS;
        }
        if (metrics.stringWidth(text + ELLIPSIS) <= maxWidth) {
            return text + ELLIPSIS;
        }
        return trimWithEllipsis(text, metrics, maxWidth);
    }

    private static String trimWithEllipsis(String text, FontMetrics metrics, int maxWidth) {
        for (int end = text.length() - 1; end > 0; end--) {
            String candidate = text.substring(0, end).stripTrailing() + ELLIPSIS;
            if (metrics.stringWidth(candidate) <= maxWidth) {
                return candidate;
            }
        }
        return ELLIPSIS;
    }
}

package com.noframe.digest.util;

import com.noframe.digest.entity.SysDailyDigest;
import com.noframe.digest.vo.DigestTopArticleVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 站长日报正文渲染：输出邮件 / 后台预览共用的完整 HTML、纯文本与摘要。
 *
 * <p>沿用 NOFRAME 邮件模板的暖纸编辑风：奶油纸底、衬线标题、墨色文字与少量橄榄绿点缀，
 * 全部使用内联样式与表格布局，保证主流邮件客户端也能正常显示。</p>
 */
public final class DigestContentRenderer {

    /** 墨色 */
    private static final String INK = "#1d1b17";
    /** 橄榄绿（品牌强调色，克制使用） */
    private static final String OLIVE = "#5f7a00";
    /** 纸色 */
    private static final String PAPER = "#fffdf8";
    /** 浅纸色（内容块） */
    private static final String PAPER_2 = "#f7f3ea";
    /** 正文灰 */
    private static final String BODY = "#5f5a4f";
    /** 次要灰 */
    private static final String MUTED = "#8a8274";
    /** 分隔线 */
    private static final String LINE = "#e7dfd1";

    private static final String SERIF = "'Songti SC','STSong','Noto Serif SC',Georgia,'Times New Roman',serif";
    private static final String SANS = "'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif";

    private static final int SUMMARY_MAX_LENGTH = 500;

    private DigestContentRenderer() {
    }

    public static Rendered render(SysDailyDigest digest, List<DigestTopArticleVO> topArticles) {
        LocalDate day = digest.getDigestDate() == null ? LocalDate.now() : digest.getDigestDate();
        List<DigestTopArticleVO> articles = topArticles == null ? List.of() : topArticles;
        long visitCount = nvl(digest.getVisitCount());
        long uniqueVisitorCount = nvl(digest.getUniqueVisitorCount());
        long errorCount = nvl(digest.getErrorCount());
        List<PendingItem> pending = List.of(
                new PendingItem("待审文章", "文章", nvl(digest.getPendingArticles())),
                new PendingItem("待审评论", "评论", nvl(digest.getPendingComments())),
                new PendingItem("待审留言", "留言", nvl(digest.getPendingGuestbook())),
                new PendingItem("待审提问", "提问", nvl(digest.getPendingQuestions())),
                new PendingItem("待审 Webmention", "Webmention", nvl(digest.getPendingWebmentions())));
        return new Rendered(
                buildHtml(day, visitCount, uniqueVisitorCount, errorCount, pending, articles),
                buildText(day, visitCount, uniqueVisitorCount, errorCount, pending, articles),
                buildSummary(day, visitCount, uniqueVisitorCount, errorCount, pending, articles));
    }

    private static String buildHtml(LocalDate day, long visitCount, long uniqueVisitorCount, long errorCount,
                                    List<PendingItem> pending, List<DigestTopArticleVO> articles) {
        String date = escape(day.toString());
        StringBuilder html = new StringBuilder(4096);
        html.append("<!doctype html>\n<html lang=\"zh-CN\">\n<head>\n")
                .append("  <meta charset=\"utf-8\">\n")
                .append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
                .append("  <meta name=\"x-apple-disable-message-reformatting\">\n")
                .append("  <title>NOFRAME 站长日报 · ").append(date).append("</title>\n")
                .append("</head>\n")
                .append("<body style=\"margin:0;padding:0;background-color:#f2ede3;-webkit-text-size-adjust:100%;\">\n")
                .append("<table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" bgcolor=\"#f2ede3\" style=\"background-color:#f2ede3;\">\n")
                .append("  <tr>\n    <td align=\"center\" style=\"padding:36px 14px 28px;\">\n")
                .append("      <table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"640\" style=\"width:640px;max-width:640px;background-color:")
                .append(PAPER).append(";border:1px solid ").append(LINE).append(";border-radius:6px;\">\n");

        // 页眉
        html.append("        <tr>\n          <td style=\"padding:32px 36px 0;\">\n")
                .append("            <div style=\"font-family:").append(SERIF)
                .append(";font-size:17px;line-height:1.2;letter-spacing:0.34em;font-weight:600;color:").append(INK)
                .append(";\">NOFRAME</div>\n")
                .append("            <div style=\"margin-top:7px;font-family:").append(SANS)
                .append(";font-size:9px;line-height:1.5;letter-spacing:0.3em;color:#a49b8c;\">PERSONAL DIGITAL LAB</div>\n")
                .append("            <div style=\"margin-top:22px;border-top:1px solid ").append(LINE)
                .append(";font-size:0;line-height:0;\">&nbsp;</div>\n")
                .append("          </td>\n        </tr>\n");

        // 标题
        html.append("        <tr>\n          <td style=\"padding:22px 36px 0;\">\n")
                .append("            <div style=\"font-family:").append(SANS)
                .append(";font-size:11px;line-height:1.5;letter-spacing:0.18em;color:").append(MUTED)
                .append(";\">站长日报 · DAILY DIGEST</div>\n")
                .append("            <h1 style=\"margin:12px 0 0;font-family:").append(SERIF)
                .append(";font-size:28px;line-height:1.4;font-weight:600;color:").append(INK).append(";\">")
                .append(date).append(" 站点日报</h1>\n")
                .append("            <p style=\"margin:14px 0 0;font-family:").append(SANS)
                .append(";font-size:14px;line-height:1.9;color:").append(BODY).append(";\">")
                .append(escape(overviewSentence(visitCount, uniqueVisitorCount, pending, errorCount)))
                .append("</p>\n")
                .append("          </td>\n        </tr>\n");

        // 数据卡片
        html.append("        <tr>\n          <td style=\"padding:24px 36px 0;\">\n")
                .append("            <table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" bgcolor=\"")
                .append(PAPER_2).append("\" style=\"background-color:").append(PAPER_2)
                .append(";border:1px solid ").append(LINE).append(";border-radius:6px;\">\n")
                .append("              <tr>\n")
                .append(statCell("当日访问量", String.valueOf(visitCount), INK))
                .append(statCell("独立访客", String.valueOf(uniqueVisitorCount), INK))
                .append(statCell("近 24h 异常", String.valueOf(errorCount), errorCount > 0 ? "#a64b32" : INK))
                .append("              </tr>\n            </table>\n")
                .append("          </td>\n        </tr>\n");

        // 热门文章
        html.append("        <tr>\n          <td style=\"padding:26px 36px 0;\">\n")
                .append("            <div style=\"font-family:").append(SANS)
                .append(";font-size:11px;line-height:1.5;letter-spacing:0.18em;color:").append(MUTED)
                .append(";\">热门文章 · TOP 5</div>\n")
                .append("            <table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"margin-top:10px;border-collapse:collapse;\">\n");
        if (articles.isEmpty()) {
            html.append("              <tr>\n                <td style=\"padding:16px 0;font-family:").append(SANS)
                    .append(";font-size:13px;line-height:1.8;color:").append(MUTED)
                    .append(";\">暂无文章浏览数据。</td>\n              </tr>\n");
        } else {
            html.append(articleHeaderRow());
            int rank = 1;
            for (DigestTopArticleVO article : articles) {
                html.append(articleRow(rank, article));
                rank++;
            }
        }
        html.append("            </table>\n          </td>\n        </tr>\n");

        // 待审清单
        html.append("        <tr>\n          <td style=\"padding:26px 36px 0;\">\n")
                .append("            <div style=\"font-family:").append(SANS)
                .append(";font-size:11px;line-height:1.5;letter-spacing:0.18em;color:").append(MUTED)
                .append(";\">待审清单 · PENDING</div>\n")
                .append("            <table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"margin-top:10px;border-collapse:collapse;\">\n");
        long pendingTotal = 0;
        for (PendingItem item : pending) {
            pendingTotal += item.count();
            html.append(pendingRow(item.label(), item.count()));
        }
        html.append("              <tr>\n                <td colspan=\"2\" style=\"padding:12px 0 0;font-family:").append(SANS)
                .append(";font-size:12px;line-height:1.8;color:").append(MUTED).append(";\">合计 ")
                .append(pendingTotal).append(" 条待处理</td>\n              </tr>\n");
        html.append("            </table>\n          </td>\n        </tr>\n");

        // 页脚
        html.append("        <tr>\n          <td style=\"padding:28px 36px 32px;\">\n")
                .append("            <table role=\"presentation\" border=\"0\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\" style=\"border-top:1px solid ")
                .append(LINE).append(";\">\n")
                .append("              <tr>\n                <td style=\"padding-top:16px;font-family:").append(SANS)
                .append(";font-size:12px;line-height:1.9;color:").append(MUTED).append(";\">")
                .append("这份日报由 NOFRAME 自动生成，仅发送给站点管理员。异常数为近 24 小时的失败登录与失败 / 异常操作日志之和。")
                .append("</td>\n              </tr>\n            </table>\n          </td>\n        </tr>\n");

        html.append("      </table>\n")
                .append("      <p style=\"margin:20px 0 0;font-family:").append(SANS)
                .append(";font-size:11px;line-height:1.8;letter-spacing:0.08em;color:#a49b8c;\">NOFRAME · 个人数字实验室</p>\n")
                .append("    </td>\n  </tr>\n</table>\n</body>\n</html>\n");
        return html.toString();
    }

    private static String statCell(String label, String value, String color) {
        return "                <td align=\"center\" width=\"33.33%\" style=\"padding:18px 8px;\">\n"
                + "                  <div style=\"font-family:" + SANS + ";font-size:11px;line-height:1.5;letter-spacing:0.12em;color:" + MUTED + ";\">"
                + escape(label) + "</div>\n"
                + "                  <div style=\"margin-top:8px;font-family:" + SERIF + ";font-size:26px;line-height:1.2;font-weight:600;color:" + color + ";\">"
                + escape(value) + "</div>\n"
                + "                </td>\n";
    }

    private static String articleHeaderRow() {
        return "              <tr>\n"
                + "                <td width=\"36\" style=\"padding:8px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:11px;line-height:1.6;letter-spacing:0.12em;color:" + MUTED + ";\">#</td>\n"
                + "                <td style=\"padding:8px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:11px;line-height:1.6;letter-spacing:0.12em;color:" + MUTED + ";\">标题</td>\n"
                + "                <td align=\"right\" width=\"96\" style=\"padding:8px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:11px;line-height:1.6;letter-spacing:0.12em;color:" + MUTED + ";\">浏览</td>\n"
                + "              </tr>\n";
    }

    private static String articleRow(int rank, DigestTopArticleVO article) {
        String title = article.getTitle() == null ? "（无标题）" : article.getTitle();
        return "              <tr>\n"
                + "                <td style=\"padding:12px 0;border-bottom:1px solid " + LINE + ";font-family:" + SERIF
                + ";font-size:15px;line-height:1.6;color:" + OLIVE + ";\">" + String.format("%02d", rank) + "</td>\n"
                + "                <td style=\"padding:12px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:13px;line-height:1.8;color:" + INK + ";word-break:break-word;\">" + escape(title) + "</td>\n"
                + "                <td align=\"right\" style=\"padding:12px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:13px;line-height:1.8;color:" + BODY + ";\">" + nvl(article.getViewCount()) + "</td>\n"
                + "              </tr>\n";
    }

    private static String pendingRow(String label, long count) {
        String color = count > 0 ? OLIVE : MUTED;
        return "              <tr>\n"
                + "                <td style=\"padding:11px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:13px;line-height:1.8;color:" + BODY + ";\">" + escape(label) + "</td>\n"
                + "                <td align=\"right\" width=\"96\" style=\"padding:11px 0;border-bottom:1px solid " + LINE + ";font-family:" + SANS
                + ";font-size:14px;line-height:1.8;font-weight:600;color:" + color + ";\">" + count + "</td>\n"
                + "              </tr>\n";
    }

    private static String buildText(LocalDate day, long visitCount, long uniqueVisitorCount, long errorCount,
                                    List<PendingItem> pending, List<DigestTopArticleVO> articles) {
        StringBuilder text = new StringBuilder();
        text.append("NOFRAME · 站长日报\n\n")
                .append("日期：").append(day).append('\n')
                .append("当日访问量：").append(visitCount).append('\n')
                .append("独立访客：").append(uniqueVisitorCount).append('\n')
                .append("近 24h 异常：").append(errorCount).append("\n\n")
                .append("热门文章 Top5：\n");
        if (articles.isEmpty()) {
            text.append("  暂无文章浏览数据\n");
        } else {
            int rank = 1;
            for (DigestTopArticleVO article : articles) {
                text.append("  ").append(rank).append(". ")
                        .append(article.getTitle() == null ? "（无标题）" : article.getTitle())
                        .append("（").append(nvl(article.getViewCount())).append(" 次浏览）\n");
                rank++;
            }
        }
        text.append("\n待审清单：\n");
        for (PendingItem item : pending) {
            text.append("  ").append(item.label()).append("：").append(item.count()).append('\n');
        }
        text.append("\n这份日报由 NOFRAME 自动生成，仅发送给站点管理员。");
        return text.toString();
    }

    private static String buildSummary(LocalDate day, long visitCount, long uniqueVisitorCount, long errorCount,
                                       List<PendingItem> pending, List<DigestTopArticleVO> articles) {
        StringBuilder summary = new StringBuilder();
        summary.append(day).append(" 站长日报：访问 ").append(visitCount).append(" 次")
                .append("（独立访客 ").append(uniqueVisitorCount).append(" 人）")
                .append("，近 24 小时异常 ").append(errorCount).append(" 条。")
                .append("待审：");
        for (int i = 0; i < pending.size(); i++) {
            if (i > 0) {
                summary.append('、');
            }
            summary.append(pending.get(i).shortLabel()).append(' ').append(pending.get(i).count());
        }
        summary.append("。热门文章：");
        if (articles.isEmpty()) {
            summary.append("暂无数据。");
        } else {
            int index = 0;
            for (DigestTopArticleVO article : articles) {
                if (index > 0) {
                    summary.append('、');
                }
                summary.append(article.getTitle() == null ? "（无标题）" : article.getTitle())
                        .append("（").append(nvl(article.getViewCount())).append("）");
                index++;
            }
            summary.append('。');
        }
        return truncate(summary.toString(), SUMMARY_MAX_LENGTH);
    }

    private static String overviewSentence(long visitCount, long uniqueVisitorCount,
                                           List<PendingItem> pending, long errorCount) {
        long pendingTotal = 0;
        for (PendingItem item : pending) {
            pendingTotal += item.count();
        }
        return "当日 " + visitCount + " 次访问、" + uniqueVisitorCount + " 位独立访客，"
                + pendingTotal + " 条内容等待处理，近 24 小时录得 " + errorCount + " 条异常。";
    }

    private static long nvl(Number value) {
        return value == null ? 0L : value.longValue();
    }

    private static String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max - 1) + "…" : value;
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /**
     * 待审项目：label 用于正文表格，shortLabel 用于摘要文本。
     */
    private record PendingItem(String label, String shortLabel, long count) {
    }

    /**
     * @param html    完整 HTML 日报正文（后台预览与邮件 HTML）
     * @param text    纯文本版本（邮件 text/plain 部分）
     * @param summary 500 字以内纯文本摘要（站内通知与列表展示）
     */
    public record Rendered(String html, String text, String summary) {
    }
}

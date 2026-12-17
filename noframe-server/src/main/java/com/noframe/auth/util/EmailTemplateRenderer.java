package com.noframe.auth.util;

import org.springframework.util.StringUtils;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NOFRAME 邮件模板：暖纸编辑风 + 内联样式，兼容主流邮件客户端。
 *
 * <p>设计取向：像一封从个人实验室寄出的信，而不是系统通知。使用奶油纸底、衬线标题、
 * 墨色按钮与少量橄榄绿点缀；同时输出 HTML 与纯文本版本。</p>
 */
public final class EmailTemplateRenderer {

    /** 墨色 */
    private static final String INK = "#1d1b17";
    /** 橄榄绿（品牌强调色，克制使用） */
    private static final String OLIVE = "#5f7a00";
    /** 砖红（未通过等负面状态） */
    private static final String RUST = "#a64b32";
    /** 纸色 */
    private static final String PAPER = "#fffdf8";
    /** 正文灰 */
    private static final String BODY = "#5f5a4f";
    /** 浅纸色（内容块） */
    private static final String PAPER_2 = "#f7f3ea";
    /** 分隔线 */
    private static final String LINE = "#e7dfd1";

    private static final String SERIF = "'Songti SC','STSong','Noto Serif SC',Georgia,'Times New Roman',serif";
    private static final String SANS = "'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif";

    private EmailTemplateRenderer() {
    }

    public static EmailContent verificationCode(String scene, String code, int expireMinutes, String siteUrl) {
        SceneContent sceneContent = sceneContent(scene);
        String safeCode = escape(code);
        String expire = String.valueOf(expireMinutes);
        String subject = "【NOFRAME】" + sceneContent.action() + "验证码";
        String text = """
                NOFRAME · %s

                你正在%s，验证码是：%s
                验证码 %s 分钟内有效，只能使用一次。

                如果不是你本人操作，忽略这封邮件就好；也请不要把验证码转发给任何人。
                %s
                """.formatted(sceneContent.title(), sceneContent.action(), code, expire,
                StringUtils.hasText(siteUrl) ? siteUrl : "NOFRAME");
        String content = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="%s" style="background-color:%s;border:1px solid %s;border-radius:6px;">
                  <tr>
                    <td align="center" style="padding:28px 20px 26px;">
                      <div style="font-family:%s;font-size:12px;line-height:1.6;letter-spacing:0.14em;color:#8a8274;">你的验证码</div>
                      <div class="email-code" style="margin-top:12px;font-family:%s;font-size:38px;line-height:1.25;letter-spacing:10px;font-weight:600;color:%s;">%s</div>
                      <div style="margin-top:12px;font-family:%s;font-size:12px;line-height:1.6;color:#8a8274;">%s 分钟内有效 · 仅可使用一次</div>
                    </td>
                  </tr>
                </table>
                """.formatted(PAPER_2, PAPER_2, LINE, SANS, SERIF, INK, safeCode, SANS, expire);
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "验证码 · VERIFICATION");
        values.put("TITLE", escape(sceneContent.title()));
        values.put("DESCRIPTION", escape(sceneContent.description()));
        values.put("PREHEADER", escape("你的验证码是 " + code + "，" + expire + " 分钟内有效。"));
        values.put("CONTENT", content);
        values.put("NOTE", escape("如果不是你本人操作，忽略这封邮件就好；请不要把验证码转发给任何人。"));
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    public static EmailContent test(String siteUrl) {
        String subject = "【NOFRAME】邮件配置测试";
        String text = """
                NOFRAME · 邮件配置测试

                收到这封邮件，说明 NOFRAME 的 SMTP 配置已经生效。
                注册、登录与找回密码的验证码都可以正常发送了。

                这封邮件由系统自动发出，不需要回复。
                %s
                """.formatted(StringUtils.hasText(siteUrl) ? siteUrl : "NOFRAME");
        String content = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="%s" style="background-color:%s;border:1px solid %s;border-radius:6px;">
                  <tr>
                    <td style="padding:22px 24px;">
                      <div style="font-family:%s;font-size:13px;line-height:1.9;color:%s;">邮件服务已经准备好了。以后注册、登录、找回密码的验证码，以及审核通知，都可以正常送达。</div>
                    </td>
                  </tr>
                </table>
                """.formatted(PAPER_2, PAPER_2, LINE, SANS, BODY);
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "系统 · SYSTEM");
        values.put("TITLE", "邮件配置已生效");
        values.put("DESCRIPTION", escape("从这封邮件开始，站点的通知会按时抵达。"));
        values.put("PREHEADER", "NOFRAME 邮件服务配置已生效。");
        values.put("CONTENT", content);
        values.put("NOTE", escape("这是一次配置测试，无需任何操作。"));
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    /**
     * 管理端审核类邮件通知（文章 / 头像 / 评论 / 留言 / 友链等）。
     */
    public static EmailContent adminReviewNotice(String title, String content, String linkPath,
                                                 String siteUrl, String adminUrl) {
        String safeTitle = StringUtils.hasText(title) ? title.trim() : "有新的内容待审核";
        String safeContent = content == null ? "" : content.trim();
        String excerpt = safeContent.length() > 200 ? safeContent.substring(0, 200) + "…" : safeContent;
        String safeAdminUrl = StringUtils.hasText(adminUrl) ? adminUrl.trim().replaceAll("/$", "") : "";
        String path = linkPath == null || linkPath.isBlank() ? "/" : linkPath.trim();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        String reviewUrl = safeAdminUrl + path;
        String subject = "【NOFRAME】" + safeTitle;
        String text = """
                NOFRAME · %s

                刚从站点收到一条新的记录：

                %s

                去后台处理：%s
                %s
                """.formatted(safeTitle, safeContent, reviewUrl,
                StringUtils.hasText(siteUrl) ? siteUrl : "NOFRAME");
        String contentBlock = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="%s" style="background-color:%s;border:1px solid %s;border-radius:6px;">
                  <tr>
                    <td style="padding:18px 22px;">
                      <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%">
                        <tr>
                          <td style="font-family:%s;font-size:11px;line-height:1.5;letter-spacing:0.14em;color:%s;">待处理</td>
                          <td align="right" style="font-family:%s;font-size:11px;line-height:1.5;color:#9a9284;">%s</td>
                        </tr>
                      </table>
                      <p style="margin:10px 0 0;font-family:%s;font-size:13px;line-height:1.9;color:%s;white-space:pre-wrap;word-break:break-word;">%s</p>
                    </td>
                  </tr>
                </table>
                <div style="margin-top:18px;">%s</div>
                """.formatted(PAPER_2, PAPER_2, LINE, SANS, OLIVE, SANS, "NOFRAME", SANS, BODY,
                escape(safeContent), button(reviewUrl, "打开管理后台"));
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "审核通知 · REVIEW");
        values.put("TITLE", escape(safeTitle));
        values.put("DESCRIPTION", escape("后台收到一条新的记录，方便的时候看一眼吧。"));
        values.put("PREHEADER", escape(safeTitle + "：" + excerpt));
        values.put("CONTENT", contentBlock);
        values.put("NOTE", escape("处理入口在管理后台。这封邮件由 NOFRAME 自动发出。"));
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    /**
     * 用户侧审核结果通知（评论 / 留言通过或拒绝）。
     */
    public static EmailContent reviewResultNotice(String kind, String nickname, String targetTitle,
                                                  String excerpt, boolean passed, String remark,
                                                  String siteUrl, String linkPath) {
        String safeKind = StringUtils.hasText(kind) ? kind.trim() : "内容";
        String safeNickname = StringUtils.hasText(nickname) ? nickname.trim() : "你好";
        String safeTarget = targetTitle == null ? "" : targetTitle.trim();
        String safeExcerpt = excerpt == null ? "" : excerpt.trim();
        if (safeExcerpt.length() > 120) {
            safeExcerpt = safeExcerpt.substring(0, 120) + "…";
        }
        String safeRemark = remark == null ? "" : remark.trim();
        String resultLabel = passed ? "已通过" : "未通过";
        String subject = "【NOFRAME】你的" + safeKind + (passed ? "已通过审核" : "未通过审核");
        String site = StringUtils.hasText(siteUrl) ? siteUrl.trim().replaceAll("/$", "") : "";
        String path = linkPath == null || linkPath.isBlank() ? "" : linkPath.trim();
        if (!path.isEmpty() && !path.startsWith("/")) {
            path = "/" + path;
        }
        String link = path.isEmpty() ? site : site + path;
        String where = safeTarget.isEmpty() ? "" : "《" + safeTarget + "》";
        String text = """
                NOFRAME · 你的%s%s审核

                %s，你在%s留下的%s%s。

                %s

                %s
                %s
                """.formatted(safeKind, resultLabel, safeNickname, where.isEmpty() ? "站点" : where,
                safeKind, resultLabel,
                safeRemark.isEmpty() ? "没有附带审核备注。" : "审核备注：" + safeRemark,
                passed && !link.isEmpty() ? "去看看：" + link : "谢谢你的参与，欢迎继续来玩。",
                site.isEmpty() ? "NOFRAME" : site);
        String accent = passed ? OLIVE : RUST;
        String remarkHtml = safeRemark.isEmpty() ? ""
                : "<p style=\"margin:12px 0 0;font-family:" + SANS + ";font-size:12px;line-height:1.8;color:#8a8274;\">审核备注：" + escape(safeRemark) + "</p>";
        String contentBlock = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="%s" style="background-color:%s;border:1px solid %s;border-radius:6px;">
                  <tr>
                    <td style="padding:18px 22px;">
                      <div style="font-family:%s;font-size:12px;line-height:1.6;letter-spacing:0.12em;color:%s;">%s</div>
                      <p style="margin:10px 0 0;font-family:%s;font-size:13px;line-height:1.9;color:%s;white-space:pre-wrap;word-break:break-word;">%s</p>
                      %s
                    </td>
                  </tr>
                </table>
                %s
                """.formatted(PAPER_2, PAPER_2, LINE, SANS, accent,
                passed ? "已通过审核" : "未通过审核", SANS, BODY, escape(safeExcerpt), remarkHtml,
                passed && !link.isEmpty() ? "<div style=\"margin-top:18px;\">" + button(link, "查看原文") + "</div>" : "");
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "审核结果 · REVIEW");
        values.put("TITLE", escape("你的" + safeKind + (passed ? "通过了审核" : "没有通过审核")));
        values.put("DESCRIPTION", escape(safeNickname + "，你在" + (where.isEmpty() ? "站点" : where)
                + "留下的" + safeKind + (passed ? "已经通过审核。" : "这次没有通过审核。")));
        values.put("PREHEADER", escape("你的" + safeKind + (passed ? "已通过审核" : "未通过审核")));
        values.put("CONTENT", contentBlock);
        values.put("NOTE", escape("这封邮件由 NOFRAME 自动发出，不需要回复。"));
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    /**
     * 留言收到站长回复通知。
     */
    public static EmailContent guestbookReplyNotice(String nickname, String originalContent,
                                                    String replyContent, String siteUrl, String linkPath) {
        String safeNickname = StringUtils.hasText(nickname) ? nickname.trim() : "你好";
        String safeOriginal = originalContent == null ? "" : originalContent.trim();
        if (safeOriginal.length() > 120) {
            safeOriginal = safeOriginal.substring(0, 120) + "…";
        }
        String safeReply = replyContent == null ? "" : replyContent.trim();
        String site = StringUtils.hasText(siteUrl) ? siteUrl.trim().replaceAll("/$", "") : "";
        String path = linkPath == null || linkPath.isBlank() ? "/guestbook" : linkPath.trim();
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        String link = site + path;
        String subject = "【NOFRAME】站长回复了你的留言";
        String text = """
                NOFRAME · 站长回复了你的留言

                %s，你在留言板收到了一条回复。

                你的留言：%s
                站长回复：%s

                去留言板看看：%s
                """.formatted(safeNickname, safeOriginal, safeReply, link);
        String contentBlock = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="%s" style="background-color:%s;border:1px solid %s;border-radius:6px;">
                  <tr>
                    <td style="padding:18px 22px;">
                      <div style="font-family:%s;font-size:11px;line-height:1.5;letter-spacing:0.14em;color:#9a9284;">你的留言</div>
                      <p style="margin:8px 0 0;font-family:%s;font-size:12px;line-height:1.8;color:#8a8274;white-space:pre-wrap;word-break:break-word;">%s</p>
                      <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" style="margin-top:16px;border-top:1px solid %s;">
                        <tr>
                          <td style="padding-top:16px;">
                            <div style="font-family:%s;font-size:11px;line-height:1.5;letter-spacing:0.14em;color:%s;">站长回复</div>
                            <p style="margin:8px 0 0;font-family:%s;font-size:14px;line-height:1.9;color:%s;white-space:pre-wrap;word-break:break-word;">%s</p>
                            <p style="margin:14px 0 0;font-family:%s;font-size:12px;line-height:1.6;color:#9a9284;">— NOFRAME 站长</p>
                          </td>
                        </tr>
                      </table>
                    </td>
                  </tr>
                </table>
                <div style="margin-top:18px;">%s</div>
                """.formatted(PAPER_2, PAPER_2, LINE, SANS, SANS, escape(safeOriginal),
                LINE, SANS, OLIVE, SERIF, INK, escape(safeReply), SANS, button(link, "去留言板看看"));
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "留言板 · GUESTBOOK");
        values.put("TITLE", "站长回复了你的留言");
        values.put("DESCRIPTION", escape(safeNickname + "，你在留言板收到了一条新回复。"));
        values.put("PREHEADER", escape("站长回复：" + safeReply));
        values.put("CONTENT", contentBlock);
        values.put("NOTE", escape("这封邮件由 NOFRAME 自动发出，不需要回复。"));
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    public static EmailContent newsletter(String subject, String siteUrl,
                                          List<DigestArticle> articles, String unsubscribeUrl) {
        String safeSubject = StringUtils.hasText(subject) ? subject.trim() : "NOFRAME 本周精选";
        List<DigestArticle> list = articles == null ? List.of() : articles;
        StringBuilder text = new StringBuilder("NOFRAME · ").append(safeSubject).append("\n\n本周精选文章：\n\n");
        StringBuilder cards = new StringBuilder();
        if (list.isEmpty()) {
            text.append("本周暂无更新。\n");
            cards.append("""
                    <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="%s" style="background-color:%s;border:1px solid %s;border-radius:6px;">
                      <tr>
                        <td align="center" style="padding:26px 16px;">
                          <p style="margin:0;font-family:%s;font-size:13px;line-height:1.8;color:#8a8274;">本周没有新的文章，下周再见。</p>
                        </td>
                      </tr>
                    </table>
                    """.formatted(PAPER_2, PAPER_2, LINE, SANS));
        } else {
            int index = 1;
            for (DigestArticle article : list) {
                String url = article.url() == null ? "" : article.url();
                String summary = article.summary() == null ? "" : article.summary();
                String time = article.publishTime() == null ? "" : article.publishTime();
                text.append(index).append(". ").append(article.title()).append("\n");
                if (StringUtils.hasText(summary)) {
                    text.append("   ").append(summary).append("\n");
                }
                if (StringUtils.hasText(time)) {
                    text.append("   ").append(time).append("\n");
                }
                text.append("   ").append(url).append("\n\n");
                cards.append("""
                        <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" style="margin-bottom:6px;">
                          <tr>
                            <td style="padding:20px 0 18px;border-bottom:1px solid %s;">
                              <div style="font-family:%s;font-size:11px;line-height:1.5;letter-spacing:0.16em;color:#9a9284;">%02d · %s</div>
                              <a href="%s" style="display:block;margin-top:8px;font-family:%s;font-size:19px;line-height:1.5;font-weight:600;color:%s;text-decoration:none;">%s</a>
                              <p style="margin:10px 0 0;font-family:%s;font-size:13px;line-height:1.9;color:%s;">%s</p>
                              <a href="%s" style="display:inline-block;margin-top:10px;font-family:%s;font-size:12px;letter-spacing:0.06em;color:%s;text-decoration:none;">继续阅读 →</a>
                            </td>
                          </tr>
                        </table>
                        """.formatted(LINE, SANS, index, escape(time), escape(url), SERIF, INK,
                        escape(article.title()), SANS, BODY, escape(summary), escape(url), SANS, OLIVE));
                index++;
            }
        }
        String note = "这封邮件由 NOFRAME 自动发出，不需要回复。";
        if (StringUtils.hasText(unsubscribeUrl)) {
            text.append("退订周报：").append(unsubscribeUrl).append("\n");
            cards.append("""
                    <p style="margin:20px 0 0;font-family:%s;font-size:11px;line-height:1.7;color:#9a9284;text-align:center;">
                      不想继续收到周报？<a href="%s" style="color:#8a8274;text-decoration:underline;">一键退订</a>
                    </p>
                    """.formatted(SANS, escape(unsubscribeUrl)));
            note = "不想继续收到周报，可以点邮件里的退订链接，或在个人中心关闭订阅。";
        }
        Map<String, String> values = baseValues(siteUrl, safeSubject);
        values.put("EYEBROW", "周末读本 · WEEKLY");
        values.put("TITLE", escape(safeSubject));
        values.put("DESCRIPTION", escape("本周整理了 " + list.size() + " 篇文章，挑几篇慢慢看。"));
        values.put("PREHEADER", escape(safeSubject + " · 本周 " + list.size() + " 篇精选"));
        values.put("CONTENT", cards.toString());
        values.put("NOTE", escape(note));
        return new EmailContent(safeSubject, text.toString().strip(), render(TEMPLATE, values));
    }

    public record DigestArticle(String title, String summary, String url, String publishTime) {
    }

    private static Map<String, String> baseValues(String siteUrl, String subject) {
        String url = StringUtils.hasText(siteUrl) ? siteUrl.trim() : "";
        String label = url.replaceFirst("^https?://", "").replaceAll("/$", "");
        if (!StringUtils.hasText(label)) {
            label = "NOFRAME";
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put("SUBJECT", escape(subject));
        values.put("SITE_HREF", escape(url));
        values.put("SITE_LABEL", escape(label));
        values.put("YEAR", String.valueOf(Year.now().getValue()));
        return values;
    }

    /**
     * 统一的墨色按钮。
     */
    private static String button(String href, String label) {
        return "<a href=\"" + escape(href) + "\" style=\"display:inline-block;padding:12px 24px;background-color:" + INK
                + ";color:#f7f4ed;font-family:" + SANS + ";font-size:12px;line-height:1.4;letter-spacing:0.08em;"
                + "text-decoration:none;border-radius:4px;\">" + escape(label) + " →</a>";
    }

    private static SceneContent sceneContent(String scene) {
        return switch (scene == null ? "" : scene) {
            case "REGISTER" -> new SceneContent("欢迎来到 NOFRAME", "注册 · REGISTER",
                    "输入下面的验证码，完成邮箱验证。", "注册");
            case "LOGIN" -> new SceneContent("登录验证", "登录 · LOGIN",
                    "输入下面的验证码，完成登录。", "登录");
            case "RESET" -> new SceneContent("重置密码", "密码 · RESET",
                    "输入下面的验证码，重新设置你的密码。", "重置密码");
            case "CHANGE" -> new SceneContent("更换绑定邮箱", "邮箱 · CHANGE",
                    "输入下面的验证码，完成新邮箱绑定。", "更换邮箱");
            case "USERNAME" -> new SceneContent("修改登录用户名", "用户名 · USERNAME",
                    "输入下面的验证码，修改登录用户名。", "修改用户名");
            case "PASSWORD" -> new SceneContent("设置登录密码", "密码 · PASSWORD",
                    "输入下面的验证码，为账号设置登录密码。", "设置登录密码");
            case "TWO_FACTOR" -> new SceneContent("重置两步验证", "安全 · RECOVERY",
                    "输入下面的验证码，关闭两步验证并重新登录。", "重置两步验证");
            default -> new SceneContent("身份验证", "验证 · VERIFY",
                    "输入下面的验证码，完成身份验证。", "身份验证");
        };
    }

    private static String render(String template, Map<String, String> values) {
        String result = template;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", entry.getValue());
        }
        return result;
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

    public record EmailContent(String subject, String text, String html) {
    }

    private record SceneContent(String title, String eyebrow, String description, String action) {
    }

    private static final String TEMPLATE = """
            <!doctype html>
            <html lang="zh-CN">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <meta name="x-apple-disable-message-reformatting">
              <meta name="color-scheme" content="light only">
              <meta name="supported-color-schemes" content="light">
              <title>{{SUBJECT}}</title>
              <style>
                @media only screen and (max-width: 620px) {
                  .email-card { width: 100% !important; }
                  .email-pad { padding-left: 24px !important; padding-right: 24px !important; }
                  .email-title { font-size: 26px !important; }
                  .email-code { font-size: 30px !important; letter-spacing: 6px !important; }
                }
              </style>
            </head>
            <body style="margin:0;padding:0;background-color:#f2ede3;-webkit-text-size-adjust:100%;">
              <div style="display:none;font-size:1px;line-height:1px;max-height:0;max-width:0;opacity:0;overflow:hidden;mso-hide:all;">{{PREHEADER}}</div>
              <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%" bgcolor="#f2ede3" style="background-color:#f2ede3;">
                <tr>
                  <td align="center" style="padding:40px 16px 32px;">
                    <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="620" class="email-card" style="width:620px;max-width:620px;background-color:#fffdf8;border:1px solid #e7dfd1;border-radius:6px;">
                      <tr>
                        <td class="email-pad" style="padding:34px 44px 0;">
                          <div style="font-family:'Songti SC','STSong','Noto Serif SC',Georgia,'Times New Roman',serif;font-size:17px;line-height:1.2;letter-spacing:0.34em;font-weight:600;color:#1d1b17;">NOFRAME</div>
                          <div style="margin-top:7px;font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:9px;line-height:1.5;letter-spacing:0.3em;color:#a49b8c;">PERSONAL DIGITAL LAB</div>
                          <div style="margin-top:22px;border-top:1px solid #e7dfd1;font-size:0;line-height:0;">&nbsp;</div>
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:22px 44px 0;">
                          <div style="font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:11px;line-height:1.5;letter-spacing:0.18em;color:#8a8274;">{{EYEBROW}}</div>
                          <h1 class="email-title" style="margin:12px 0 0;font-family:'Songti SC','STSong','Noto Serif SC',Georgia,'Times New Roman',serif;font-size:30px;line-height:1.4;letter-spacing:0.01em;font-weight:600;color:#1d1b17;">{{TITLE}}</h1>
                          <p style="margin:14px 0 0;font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:14px;line-height:1.9;color:#5f5a4f;">{{DESCRIPTION}}</p>
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:26px 44px 0;">
                          {{CONTENT}}
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:26px 44px 0;">
                          <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%" style="border-top:1px solid #e7dfd1;">
                            <tr>
                              <td style="padding-top:18px;font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:12px;line-height:1.9;color:#8a8274;">{{NOTE}}</td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:28px 44px 34px;">
                          <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%">
                            <tr>
                              <td style="font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:11px;line-height:1.7;color:#a49b8c;">
                                <a href="{{SITE_HREF}}" style="color:#5f7a00;text-decoration:none;">{{SITE_LABEL}}</a>
                              </td>
                              <td align="right" style="font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:11px;line-height:1.7;color:#a49b8c;">{{YEAR}} · NOFRAME</td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                    </table>
                    <p style="margin:20px 0 0;font-family:'PingFang SC','Hiragino Sans GB','Microsoft YaHei',-apple-system,BlinkMacSystemFont,'Helvetica Neue',Arial,sans-serif;font-size:11px;line-height:1.8;letter-spacing:0.08em;color:#a49b8c;">NOFRAME · 个人数字实验室</p>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """;
}

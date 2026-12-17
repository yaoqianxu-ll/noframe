package com.noframe.auth.util;

import org.springframework.util.StringUtils;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NOFRAME 邮件模板：深色品牌卡片 + 内联样式，兼容主流邮件客户端。
 *
 * <p>同时输出 HTML 与纯文本版本，HTML 被客户端屏蔽时仍可阅读验证码。</p>
 */
public final class EmailTemplateRenderer {

    private static final String ACID = "#c8ff2e";
    private static final String INK = "#0b0b0c";

    private EmailTemplateRenderer() {
    }

    public static EmailContent verificationCode(String scene, String code, int expireMinutes, String siteUrl) {
        SceneContent sceneContent = sceneContent(scene);
        String safeCode = escape(code);
        String expire = String.valueOf(expireMinutes);
        String subject = "【NOFRAME】" + sceneContent.action() + "验证码";
        String text = """
                NOFRAME · %s

                你正在执行「%s」操作，验证码：%s
                验证码 %s 分钟内有效，仅可使用一次。

                如果不是你本人操作，请忽略此邮件，不要向任何人透露验证码。
                %s
                """.formatted(sceneContent.title(), sceneContent.action(), code, expire,
                StringUtils.hasText(siteUrl) ? siteUrl : "NOFRAME");
        String content = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="#151515" style="background-color:#151515;border:1px dashed #3b3b3b;border-radius:12px;">
                  <tr>
                    <td align="center" style="padding:22px 16px 24px;">
                      <div style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:11px;line-height:1.4;letter-spacing:2px;color:#7c7c7c;text-transform:uppercase;">YOUR CODE</div>
                      <div class="email-code" style="margin-top:10px;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:38px;line-height:1.2;letter-spacing:11px;font-weight:700;color:%s;">%s</div>
                    </td>
                  </tr>
                </table>
                <p style="margin:14px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:12px;line-height:1.6;color:#7c7c7c;text-align:center;">验证码 %s 分钟内有效，仅可使用一次。</p>
                """.formatted(ACID, safeCode, expire);
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", escape(sceneContent.eyebrow()));
        values.put("TITLE", escape(sceneContent.title()));
        values.put("DESCRIPTION", escape(sceneContent.description()));
        values.put("PREHEADER", escape("验证码 " + code + "，" + expire + " 分钟内有效。"));
        values.put("CONTENT", content);
        values.put("NOTE", escape("如果你没有发起这次操作，请忽略此邮件。NOFRAME 不会通过任何方式向你索取验证码。"));
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    public static EmailContent test(String siteUrl) {
        String subject = "【NOFRAME】邮件配置测试";
        String text = """
                NOFRAME · 邮件配置测试

                收到这封邮件，说明 NOFRAME 的 SMTP 配置已生效。
                你现在可以在管理后台正常发送注册、登录与找回验证码。

                此邮件由系统自动发送，请勿直接回复。
                %s
                """.formatted(StringUtils.hasText(siteUrl) ? siteUrl : "NOFRAME");
        String content = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="#151515" style="background-color:#151515;border:1px solid #2e2e2e;border-radius:12px;">
                  <tr>
                    <td align="center" style="padding:30px 16px 30px;">
                      <div style="width:54px;height:54px;line-height:54px;border-radius:50%%;background-color:%s;color:%s;font-family:'Helvetica Neue',Arial,sans-serif;font-size:27px;font-weight:700;">&#10003;</div>
                      <div style="margin-top:14px;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:11px;line-height:1.4;letter-spacing:3px;color:%s;text-transform:uppercase;">SMTP READY</div>
                      <p style="margin:10px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:13px;line-height:1.7;color:#b5b5b5;">邮件服务配置已生效。</p>
                    </td>
                  </tr>
                </table>
                """.formatted(ACID, INK, ACID);
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "SYSTEM CHECK");
        values.put("TITLE", "邮件配置已生效");
        values.put("DESCRIPTION", "收到这封邮件，说明 NOFRAME 的 SMTP 配置可以正常发信。");
        values.put("PREHEADER", "NOFRAME 邮件服务配置已生效。");
        values.put("CONTENT", content);
        values.put("NOTE", "这是一次配置测试，无需任何操作。此邮件由系统自动发送，请勿直接回复。");
        return new EmailContent(subject, text.strip(), render(TEMPLATE, values));
    }

    /**
     * 管理端审核类邮件通知（文章 / 头像 / 评论 / 留言 / 友链等）。
     */
    public static EmailContent adminReviewNotice(String title, String content, String linkPath,
                                                 String siteUrl, String adminUrl) {
        String safeTitle = StringUtils.hasText(title) ? title.trim() : "有新的审核待处理";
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

                %s

                前往管理后台处理：%s
                %s
                """.formatted(safeTitle, safeContent, reviewUrl,
                StringUtils.hasText(siteUrl) ? siteUrl : "NOFRAME");
        String contentBlock = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="#151515" style="background-color:#151515;border:1px solid #2e2e2e;border-radius:12px;">
                  <tr>
                    <td style="padding:18px 20px;">
                      <div style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;letter-spacing:2px;color:#7c7c7c;text-transform:uppercase;">ADMIN REVIEW</div>
                      <p style="margin:10px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:13px;line-height:1.8;color:#b5b5b5;white-space:pre-wrap;word-break:break-word;">%s</p>
                    </td>
                  </tr>
                </table>
                <a href="%s" style="display:inline-block;margin-top:16px;padding:11px 22px;background-color:%s;color:%s;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:11px;letter-spacing:1px;text-decoration:none;border-radius:8px;">前往后台处理 →</a>
                """.formatted(escape(safeContent), escape(reviewUrl), ACID, INK);
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "ADMIN REVIEW");
        values.put("TITLE", escape(safeTitle));
        values.put("DESCRIPTION", escape("管理后台有一条新的审核 / 申请记录，请及时处理。"));
        values.put("PREHEADER", escape(safeTitle + "：" + excerpt));
        values.put("CONTENT", contentBlock);
        values.put("NOTE", escape("请前往管理后台完成审核。此邮件由 NOFRAME 系统自动发送，请勿直接回复。"));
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
        String resultLabel = passed ? "已通过审核" : "未通过审核";
        String subject = "【NOFRAME】你的" + safeKind + resultLabel;
        String site = StringUtils.hasText(siteUrl) ? siteUrl.trim().replaceAll("/$", "") : "";
        String path = linkPath == null || linkPath.isBlank() ? "" : linkPath.trim();
        if (!path.isEmpty() && !path.startsWith("/")) {
            path = "/" + path;
        }
        String link = path.isEmpty() ? site : site + path;
        String where = safeTarget.isEmpty() ? "" : "（" + safeTarget + "）";
        String text = """
                NOFRAME · %s%s

                %s，你的%s%s%s。

                %s

                %s
                %s
                """.formatted(safeKind, resultLabel, safeNickname, safeKind, where, resultLabel,
                safeRemark.isEmpty() ? "备注：无" : "审核备注：" + safeRemark,
                passed && !link.isEmpty() ? "前往查看：" + link : "感谢你的参与。",
                site.isEmpty() ? "NOFRAME" : site);
        String accent = passed ? ACID : "#ff5c28";
        String contentBlock = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="#151515" style="background-color:#151515;border:1px solid #2e2e2e;border-radius:12px;">
                  <tr>
                    <td style="padding:18px 20px;">
                      <div style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;letter-spacing:2px;color:%s;text-transform:uppercase;">%s</div>
                      <p style="margin:10px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:13px;line-height:1.8;color:#b5b5b5;white-space:pre-wrap;word-break:break-word;">%s</p>
                      %s
                    </td>
                  </tr>
                </table>
                %s
                """.formatted(accent, passed ? "APPROVED" : "REJECTED", escape(safeExcerpt),
                safeRemark.isEmpty() ? "" : "<p style=\"margin:10px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:12px;line-height:1.7;color:#8d8d93;\">审核备注：" + escape(safeRemark) + "</p>",
                passed && !link.isEmpty()
                        ? "<a href=\"" + escape(link) + "\" style=\"display:inline-block;margin-top:16px;padding:11px 22px;background-color:" + ACID + ";color:" + INK + ";font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:11px;letter-spacing:1px;text-decoration:none;border-radius:8px;\">前往查看 →</a>"
                        : "");
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "REVIEW RESULT");
        values.put("TITLE", escape("你的" + safeKind + resultLabel));
        values.put("DESCRIPTION", escape(safeNickname + "，你的" + safeKind + where + resultLabel + "。"));
        values.put("PREHEADER", escape("你的" + safeKind + resultLabel));
        values.put("CONTENT", contentBlock);
        values.put("NOTE", escape("此邮件由 NOFRAME 系统自动发送，请勿直接回复。"));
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

                %s，你在留言板留下的留言收到了站长回复：

                你的留言：%s
                站长回复：%s

                前往留言板查看：%s
                """.formatted(safeNickname, safeOriginal, safeReply, link);
        String contentBlock = """
                <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" bgcolor="#151515" style="background-color:#151515;border:1px solid #2e2e2e;border-radius:12px;">
                  <tr>
                    <td style="padding:18px 20px;">
                      <div style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;letter-spacing:2px;color:#7c7c7c;text-transform:uppercase;">YOUR MESSAGE</div>
                      <p style="margin:8px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:12px;line-height:1.7;color:#8d8d93;white-space:pre-wrap;word-break:break-word;">%s</p>
                      <div style="margin-top:14px;padding-top:14px;border-top:1px solid #2e2e2e;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;letter-spacing:2px;color:%s;text-transform:uppercase;">站长回复</div>
                      <p style="margin:8px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:13px;line-height:1.8;color:#e6e3dc;white-space:pre-wrap;word-break:break-word;">%s</p>
                    </td>
                  </tr>
                </table>
                <a href="%s" style="display:inline-block;margin-top:16px;padding:11px 22px;background-color:%s;color:%s;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:11px;letter-spacing:1px;text-decoration:none;border-radius:8px;">前往留言板查看 →</a>
                """.formatted(escape(safeOriginal), ACID, escape(safeReply), escape(link), ACID, INK);
        Map<String, String> values = baseValues(siteUrl, subject);
        values.put("EYEBROW", "GUESTBOOK REPLY");
        values.put("TITLE", "站长回复了你的留言");
        values.put("DESCRIPTION", escape(safeNickname + "，你在留言板留下的留言收到了站长回复。"));
        values.put("PREHEADER", escape("站长回复：" + safeReply));
        values.put("CONTENT", contentBlock);
        values.put("NOTE", escape("此邮件由 NOFRAME 系统自动发送，请勿直接回复。"));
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
                    <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%" bgcolor="#151515" style="background-color:#151515;border:1px solid #2e2e2e;border-radius:12px;">
                      <tr>
                        <td align="center" style="padding:26px 16px;">
                          <p style="margin:0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:13px;line-height:1.7;color:#8d8d93;">本周暂无新文章，下周见。</p>
                        </td>
                      </tr>
                    </table>
                    """);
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
                        <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%%" style="margin-bottom:14px;">
                          <tr>
                            <td style="padding:18px 20px;background-color:#151515;border:1px solid #2e2e2e;border-radius:12px;">
                              <div style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;letter-spacing:2px;color:#7c7c7c;text-transform:uppercase;">%02d · %s</div>
                              <a href="%s" style="display:block;margin-top:8px;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:18px;line-height:1.4;font-weight:600;color:#f2efe9;text-decoration:none;">%s</a>
                              <p style="margin:10px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:13px;line-height:1.7;color:#b5b5b5;">%s</p>
                              <a href="%s" style="display:inline-block;margin-top:12px;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:11px;letter-spacing:1px;color:%s;text-decoration:none;">READ ARTICLE →</a>
                            </td>
                          </tr>
                        </table>
                        """.formatted(index, escape(time), escape(url), escape(article.title()),
                        escape(summary), escape(url), ACID));
                index++;
            }
        }
        String note = "此邮件由 NOFRAME 系统自动发送，请勿直接回复。";
        if (StringUtils.hasText(unsubscribeUrl)) {
            text.append("退订周报：").append(unsubscribeUrl).append("\n");
            cards.append("""
                    <p style="margin:18px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:11px;line-height:1.6;color:#7c7c7c;text-align:center;">
                      不想继续收到周报？<a href="%s" style="color:#7c7c7c;text-decoration:underline;">点击退订</a>
                    </p>
                    """.formatted(escape(unsubscribeUrl)));
            note = "不想继续收到周报，可点击邮件中的退订链接，或在站点个人中心关闭订阅。";
        }
        Map<String, String> values = baseValues(siteUrl, safeSubject);
        values.put("EYEBROW", "WEEKLY DIGEST");
        values.put("TITLE", escape(safeSubject));
        values.put("DESCRIPTION", escape("本周更新已为你整理好，共 " + list.size() + " 篇文章。"));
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

    private static SceneContent sceneContent(String scene) {
        return switch (scene == null ? "" : scene) {
            case "REGISTER" -> new SceneContent("完成注册", "CREATE YOUR SPACE",
                    "欢迎来到 NOFRAME。输入以下验证码，完成邮箱验证。", "注册");
            case "LOGIN" -> new SceneContent("登录验证", "LOGIN VERIFICATION",
                    "使用以下验证码完成登录。", "登录");
            case "RESET" -> new SceneContent("重置密码", "RESET YOUR ACCESS",
                    "使用以下验证码重置你的密码。", "重置密码");
            case "CHANGE" -> new SceneContent("更换绑定邮箱", "BIND NEW INBOX",
                    "使用以下验证码完成新邮箱绑定。", "更换邮箱");
            case "USERNAME" -> new SceneContent("修改登录用户名", "UPDATE YOUR IDENTITY",
                    "使用以下验证码修改登录用户名。", "修改用户名");
            case "PASSWORD" -> new SceneContent("设置登录密码", "SET YOUR PASSWORD",
                    "使用以下验证码为当前账号设置登录密码。", "设置登录密码");
            case "TWO_FACTOR" -> new SceneContent("重置两步验证", "RECOVER YOUR ACCESS",
                    "使用以下验证码关闭两步验证并重新登录。", "重置两步验证");
            default -> new SceneContent("身份验证", "VERIFY YOUR IDENTITY",
                    "使用以下验证码完成身份验证。", "身份验证");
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
            <html lang="zh-CN" style="color-scheme:light dark; supported-color-schemes:light dark;">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <meta name="x-apple-disable-message-reformatting">
              <meta name="color-scheme" content="light dark">
              <title>{{SUBJECT}}</title>
              <style>
                @media only screen and (max-width: 620px) {
                  .email-card { width: 100% !important; }
                  .email-pad { padding-left: 22px !important; padding-right: 22px !important; }
                  .email-title { font-size: 24px !important; }
                  .email-code { font-size: 30px !important; letter-spacing: 6px !important; }
                }
              </style>
            </head>
            <body style="margin:0;padding:0;background-color:#efe9dc;-webkit-text-size-adjust:100%;">
              <div style="display:none;font-size:1px;line-height:1px;max-height:0;max-width:0;opacity:0;overflow:hidden;mso-hide:all;">{{PREHEADER}}</div>
              <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%" bgcolor="#efe9dc" style="background-color:#efe9dc;">
                <tr>
                  <td align="center" style="padding:36px 16px 28px;">
                    <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="600" class="email-card" style="width:600px;max-width:600px;background-color:#0b0b0c;border:1px solid #242424;border-radius:18px;overflow:hidden;">
                      <tr>
                        <td height="6" bgcolor="#c8ff2e" style="height:6px;line-height:6px;font-size:0;">&nbsp;</td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:34px 40px 0;">
                          <div style="font-family:'Space Grotesk','Helvetica Neue',Arial,sans-serif;font-size:19px;line-height:1.2;letter-spacing:4px;font-weight:700;color:#ffffff;">NOFRAME<span style="color:#c8ff2e;">.</span></div>
                          <div style="margin-top:8px;font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;line-height:1.4;letter-spacing:3px;color:#7c7c7c;text-transform:uppercase;">{{EYEBROW}}</div>
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:26px 40px 0;">
                          <h1 class="email-title" style="margin:0;font-family:'Space Grotesk','Helvetica Neue',Arial,sans-serif;font-size:30px;line-height:1.25;letter-spacing:-0.5px;font-weight:600;color:#ffffff;">{{TITLE}}</h1>
                          <p style="margin:14px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:14px;line-height:1.85;color:#b5b5b5;">{{DESCRIPTION}}</p>
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:26px 40px 0;">
                          {{CONTENT}}
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:26px 40px 0;">
                          <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%" style="border-top:1px solid #262626;">
                            <tr>
                              <td style="padding-top:18px;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:12px;line-height:1.8;color:#8a8a8a;">{{NOTE}}</td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                      <tr>
                        <td class="email-pad" style="padding:28px 40px 34px;">
                          <table role="presentation" border="0" cellpadding="0" cellspacing="0" width="100%">
                            <tr>
                              <td style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;line-height:1.6;letter-spacing:1px;color:#5f5f5f;">
                                <a href="{{SITE_HREF}}" style="color:#6f6f6f;text-decoration:none;">{{SITE_LABEL}}</a>
                              </td>
                              <td align="right" style="font-family:'JetBrains Mono','SFMono-Regular',Consolas,monospace;font-size:10px;line-height:1.6;color:#5f5f5f;">{{YEAR}} · NOFRAME</td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                    </table>
                    <p style="margin:18px 0 0;font-family:'Inter','Helvetica Neue',Arial,sans-serif;font-size:11px;line-height:1.7;color:#8f8777;">此邮件由系统自动发送，请勿直接回复。</p>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """;
}

package com.noframe.site.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * RSS 2.0 / Atom 1.0 订阅源生成。
 */
@Service
@RequiredArgsConstructor
public class FeedService {

    private static final int MAX_ITEMS = 20;
    private static final int MAX_SUMMARY_LENGTH = 300;
    private static final DateTimeFormatter RSS_DATE = DateTimeFormatter.RFC_1123_DATE_TIME;
    private static final DateTimeFormatter ATOM_DATE = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final BlogArticleMapper articleMapper;
    private final SiteUrlProvider siteUrlProvider;

    public String rss() {
        String domain = siteUrlProvider.domain();
        String name = siteUrlProvider.siteName();
        String description = siteUrlProvider.siteDescription();
        List<BlogArticle> articles = latestArticles();
        LocalDateTime latest = latestTime(articles);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<rss version=\"2.0\" xmlns:atom=\"http://www.w3.org/2005/Atom\">\n");
        xml.append("  <channel>\n");
        element(xml, "    ", "title", name);
        element(xml, "    ", "link", domain + "/");
        element(xml, "    ", "description", description);
        element(xml, "    ", "language", "zh-CN");
        element(xml, "    ", "generator", "NOFRAME");
        xml.append("    <atom:link href=\"").append(escape(domain + "/feed.xml"))
                .append("\" rel=\"self\" type=\"application/rss+xml\"/>\n");
        if (latest != null) {
            element(xml, "    ", "lastBuildDate", latest.atZone(ZONE).format(RSS_DATE));
        }
        for (BlogArticle article : articles) {
            String link = articleLink(domain, article);
            xml.append("    <item>\n");
            element(xml, "      ", "title", displayTitle(article));
            element(xml, "      ", "link", link);
            element(xml, "      ", "guid", link);
            element(xml, "      ", "pubDate", itemDate(article).atZone(ZONE).format(RSS_DATE));
            element(xml, "      ", "description", displaySummary(article));
            xml.append("    </item>\n");
        }
        xml.append("  </channel>\n");
        xml.append("</rss>\n");
        return xml.toString();
    }

    public String atom() {
        String domain = siteUrlProvider.domain();
        String name = siteUrlProvider.siteName();
        String description = siteUrlProvider.siteDescription();
        List<BlogArticle> articles = latestArticles();
        LocalDateTime latest = latestTime(articles);
        if (latest == null) {
            latest = LocalDateTime.now();
        }

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<feed xmlns=\"http://www.w3.org/2005/Atom\">\n");
        element(xml, "  ", "title", name);
        if (StringUtils.hasText(description)) {
            element(xml, "  ", "subtitle", description);
        }
        element(xml, "  ", "id", domain + "/");
        xml.append("  <link href=\"").append(escape(domain + "/")).append("\"/>\n");
        xml.append("  <link href=\"").append(escape(domain + "/atom.xml")).append("\" rel=\"self\"/>\n");
        element(xml, "  ", "updated", latest.atZone(ZONE).format(ATOM_DATE));
        xml.append("  <author><name>").append(escape(name)).append("</name></author>\n");
        for (BlogArticle article : articles) {
            String link = articleLink(domain, article);
            String date = itemDate(article).atZone(ZONE).format(ATOM_DATE);
            xml.append("  <entry>\n");
            element(xml, "    ", "title", displayTitle(article));
            xml.append("    <link href=\"").append(escape(link)).append("\"/>\n");
            element(xml, "    ", "id", link);
            element(xml, "    ", "published", date);
            element(xml, "    ", "updated", date);
            element(xml, "    ", "summary", displaySummary(article));
            xml.append("  </entry>\n");
        }
        xml.append("</feed>\n");
        return xml.toString();
    }

    private List<BlogArticle> latestArticles() {
        return articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .isNotNull(BlogArticle::getSlug)
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId)
                .last("LIMIT " + MAX_ITEMS));
    }

    private LocalDateTime latestTime(List<BlogArticle> articles) {
        LocalDateTime latest = null;
        for (BlogArticle article : articles) {
            LocalDateTime time = itemDate(article);
            if (latest == null || time.isAfter(latest)) {
                latest = time;
            }
        }
        return latest;
    }

    private LocalDateTime itemDate(BlogArticle article) {
        if (article.getPublishTime() != null) {
            return article.getPublishTime();
        }
        if (article.getUpdateTime() != null) {
            return article.getUpdateTime();
        }
        if (article.getCreateTime() != null) {
            return article.getCreateTime();
        }
        return LocalDateTime.now();
    }

    private String articleLink(String domain, BlogArticle article) {
        return domain + "/journal/" + article.getSlug();
    }

    private String displayTitle(BlogArticle article) {
        return StringUtils.hasText(article.getTitle()) ? article.getTitle() : "无标题";
    }

    private String displaySummary(BlogArticle article) {
        String summary = article.getSummary();
        if (!StringUtils.hasText(summary)) {
            summary = article.getSubtitle();
        }
        if (!StringUtils.hasText(summary)) {
            summary = displayTitle(article);
        }
        String value = summary.replaceAll("\\s+", " ").trim();
        return value.length() <= MAX_SUMMARY_LENGTH ? value : value.substring(0, MAX_SUMMARY_LENGTH) + "…";
    }

    private void element(StringBuilder xml, String indent, String name, String value) {
        xml.append(indent).append('<').append(name).append('>')
                .append(escape(value)).append("</").append(name).append(">\n");
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}

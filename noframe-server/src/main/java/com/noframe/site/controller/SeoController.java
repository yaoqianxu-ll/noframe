package com.noframe.site.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.config.NoframeProperties;
import com.noframe.gallery.entity.BlogAlbum;
import com.noframe.gallery.mapper.BlogAlbumMapper;
import com.noframe.laboratory.entity.BlogLab;
import com.noframe.laboratory.mapper.BlogLabMapper;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.series.entity.BlogSeries;
import com.noframe.series.mapper.BlogSeriesMapper;
import com.noframe.site.service.SiteConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * SEO 站点文件：robots.txt 与 sitemap.xml。
 */
@RestController
@RequiredArgsConstructor
public class SeoController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final SiteConfigService siteConfigService;
    private final NoframeProperties properties;
    private final BlogArticleMapper articleMapper;
    private final BlogProjectMapper projectMapper;
    private final BlogLabMapper labMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogSeriesMapper seriesMapper;
    private final BlogAlbumMapper albumMapper;

    @GetMapping(value = "/robots.txt", produces = "text/plain;charset=UTF-8")
    public String robots() {
        Map<String, Map<String, String>> config = siteConfigService.getPublicConfig();
        String robots = config.getOrDefault("seo", Map.of()).getOrDefault("robots_txt", "");
        if (!StringUtils.hasText(robots)) {
            robots = "User-agent: *\nAllow: /\n";
        }
        String domain = domain(config);
        if (!robots.contains("Sitemap:")) {
            robots = robots.stripTrailing() + "\n\nSitemap: " + domain + "/sitemap.xml\n";
        }
        return robots;
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemap() {
        Map<String, Map<String, String>> config = siteConfigService.getPublicConfig();
        String domain = domain(config);
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");

        appendUrl(xml, domain + "/", null, "1.0", "daily");
        appendUrl(xml, domain + "/journal", null, "0.9", "daily");
        appendUrl(xml, domain + "/works", null, "0.8", "weekly");
        appendUrl(xml, domain + "/lab", null, "0.8", "weekly");
        appendUrl(xml, domain + "/notes", null, "0.8", "weekly");
        appendUrl(xml, domain + "/series", null, "0.7", "weekly");
        appendUrl(xml, domain + "/gallery", null, "0.7", "weekly");
        appendUrl(xml, domain + "/archive", null, "0.5", "monthly");
        appendUrl(xml, domain + "/guestbook", null, "0.4", "monthly");
        appendUrl(xml, domain + "/links", null, "0.5", "monthly");
        appendUrl(xml, domain + "/about", null, "0.6", "monthly");
        appendUrl(xml, domain + "/stats", null, "0.6", "weekly");
        appendUrl(xml, domain + "/now", null, "0.6", "weekly");
        appendUrl(xml, domain + "/tools", null, "0.5", "monthly");

        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .select(BlogArticle::getSlug, BlogArticle::getUpdateTime));
        for (BlogArticle article : articles) {
            appendUrl(xml, domain + "/journal/" + escape(article.getSlug()),
                    article.getUpdateTime(), "0.8", "monthly");
        }

        List<BlogProject> projects = projectMapper.selectList(new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getStatus, 1)
                .select(BlogProject::getSlug, BlogProject::getUpdateTime));
        for (BlogProject project : projects) {
            appendUrl(xml, domain + "/works/" + escape(project.getSlug()),
                    project.getUpdateTime(), "0.7", "monthly");
        }

        List<BlogLab> labs = labMapper.selectList(new LambdaQueryWrapper<BlogLab>()
                .eq(BlogLab::getStatus, 1)
                .select(BlogLab::getSlug, BlogLab::getUpdateTime));
        for (BlogLab lab : labs) {
            appendUrl(xml, domain + "/lab/" + escape(lab.getSlug()),
                    lab.getUpdateTime(), "0.6", "monthly");
        }

        List<BlogNote> notes = noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1)
                .select(BlogNote::getSlug, BlogNote::getUpdateTime));
        for (BlogNote note : notes) {
            appendUrl(xml, domain + "/notes/" + escape(note.getSlug()),
                    note.getUpdateTime(), "0.6", "monthly");
        }

        List<BlogSeries> seriesList = seriesMapper.selectList(new LambdaQueryWrapper<BlogSeries>()
                .eq(BlogSeries::getStatus, 1)
                .select(BlogSeries::getSlug, BlogSeries::getUpdateTime));
        for (BlogSeries series : seriesList) {
            appendUrl(xml, domain + "/series/" + escape(series.getSlug()),
                    series.getUpdateTime(), "0.6", "monthly");
        }

        List<BlogAlbum> albums = albumMapper.selectList(new LambdaQueryWrapper<BlogAlbum>()
                .eq(BlogAlbum::getStatus, 1)
                .select(BlogAlbum::getSlug, BlogAlbum::getUpdateTime));
        for (BlogAlbum album : albums) {
            appendUrl(xml, domain + "/gallery/" + escape(album.getSlug()),
                    album.getUpdateTime(), "0.6", "monthly");
        }

        xml.append("</urlset>\n");
        return xml.toString();
    }

    private void appendUrl(StringBuilder xml, String loc, LocalDateTime lastmod, String priority, String changefreq) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escape(loc)).append("</loc>\n");
        if (lastmod != null) {
            xml.append("    <lastmod>").append(lastmod.format(DATE_FORMAT)).append("</lastmod>\n");
        }
        xml.append("    <changefreq>").append(changefreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private String domain(Map<String, Map<String, String>> config) {
        String domain = config.getOrDefault("basic", Map.of()).getOrDefault("site_domain", "");
        if (!StringUtils.hasText(domain)) {
            domain = properties.getSiteUrl();
        }
        return domain.replaceAll("/$", "");
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

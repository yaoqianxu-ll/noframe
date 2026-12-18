package com.noframe.og;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.site.service.SiteUrlProvider;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * 文章动态分享图（公开接口，无需登录）：
 * 无封面文章在 SEO og:image 中使用该 PNG。
 */
@RestController
@RequestMapping("/api/v1/og")
@RequiredArgsConstructor
@Tag(name = "分享图")
public class OgImageController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd");
    private static final CacheControl CACHE_CONTROL = CacheControl.maxAge(3600, TimeUnit.SECONDS).cachePublic();
    private static final String PNG_SUFFIX = ".png";

    private final OgImageService ogImageService;
    private final BlogArticleMapper articleMapper;
    private final BlogCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;
    private final SiteUrlProvider siteUrlProvider;

    @GetMapping(value = {"/article/{slug}.png", "/article/{slug}"}, produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "文章分享图（PNG，1200x630）")
    public ResponseEntity<byte[]> articleImage(@PathVariable String slug) {
        // 两条路径模式都可能命中：命中 {slug} 时 slug 会带上 .png 后缀，这里统一剥掉后再查
        String normalized = slug.endsWith(PNG_SUFFIX)
                ? slug.substring(0, slug.length() - PNG_SUFFIX.length())
                : slug;
        BlogArticle article = findPublished(normalized);
        if (article == null && !normalized.equals(slug)) {
            article = findPublished(slug);
        }
        if (article == null) {
            return ResponseEntity.notFound().build();
        }

        String title = article.getTitle() == null ? "" : article.getTitle();
        String summary = StringUtils.hasText(article.getSummary()) ? article.getSummary() : title;
        LocalDateTime time = article.getPublishTime() != null ? article.getPublishTime() : article.getCreateTime();

        byte[] png = ogImageService.render(new OgImageRequest(
                title,
                summary,
                authorName(article.getAuthorId()),
                time == null ? null : time.format(DATE_FORMAT),
                categoryName(article.getCategoryId()),
                siteUrlProvider.siteName()));

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CACHE_CONTROL)
                .body(png);
    }

    /** 仅取已发布（status=1）且审核通过（reviewStatus=2）的文章，只查询画图需要的字段。 */
    private BlogArticle findPublished(String slug) {
        if (!StringUtils.hasText(slug)) {
            return null;
        }
        return articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .select(BlogArticle::getId, BlogArticle::getTitle, BlogArticle::getSlug, BlogArticle::getSummary,
                        BlogArticle::getAuthorId, BlogArticle::getCategoryId,
                        BlogArticle::getPublishTime, BlogArticle::getCreateTime)
                .eq(BlogArticle::getSlug, slug)
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .last("LIMIT 1"));
    }

    private String authorName(Long authorId) {
        if (authorId == null) {
            return null;
        }
        SysUser user = userMapper.selectById(authorId);
        if (user == null) {
            return null;
        }
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private String categoryName(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        return category == null ? null : category.getName();
    }
}

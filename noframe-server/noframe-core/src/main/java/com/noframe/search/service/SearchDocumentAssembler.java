package com.noframe.search.service;

import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteTagMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectTagMapper;
import com.noframe.search.entity.SearchDocument;
import com.noframe.search.enums.SearchContentType;
import com.noframe.search.util.SearchTextUtils;
import com.noframe.tag.entity.BlogTag;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 把三类内容装配为统一的检索文档，索引同步与 MySQL 兜底检索共用。
 */
@Component
@RequiredArgsConstructor
public class SearchDocumentAssembler {

    private final BlogArticleTagMapper articleTagMapper;
    private final BlogNoteTagMapper noteTagMapper;
    private final BlogProjectTagMapper projectTagMapper;
    private final BlogCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;

    public SearchDocument fromArticle(BlogArticle article) {
        SearchDocument document = baseDocument(SearchContentType.ARTICLE, article.getId());
        document.setTitle(article.getTitle());
        document.setSummary(StringUtils.hasText(article.getSummary()) ? article.getSummary() : article.getSubtitle());
        document.setContent(SearchTextUtils.plainText(join(article.getSubtitle(), article.getContent())));
        document.setSlug(article.getSlug());
        document.setCover(article.getCover());
        document.setCategoryName(categoryName(article.getCategoryId()));
        document.setTags(tagNames(articleTagMapper.selectTagsByArticleId(article.getId())));
        document.setAuthorName(authorName(article.getAuthorId()));
        document.setPublishTime(firstNonNull(article.getPublishTime(), article.getCreateTime()));
        document.setViewCount(article.getViewCount() == null ? 0L : article.getViewCount());
        return document;
    }

    public SearchDocument fromNote(BlogNote note) {
        SearchDocument document = baseDocument(SearchContentType.NOTE, note.getId());
        document.setTitle(note.getTitle());
        document.setSummary(note.getSummary());
        document.setContent(SearchTextUtils.plainText(note.getContent()));
        document.setSlug(note.getSlug());
        document.setCover("");
        document.setCategoryName(categoryName(note.getCategoryId()));
        document.setTags(tagNames(noteTagMapper.selectTagsByNoteId(note.getId())));
        document.setAuthorName("");
        document.setPublishTime(firstNonNull(note.getPublishTime(), note.getCreateTime()));
        document.setViewCount(note.getViewCount() == null ? 0L : note.getViewCount());
        return document;
    }

    public SearchDocument fromProject(BlogProject project) {
        SearchDocument document = baseDocument(SearchContentType.PROJECT, project.getId());
        document.setTitle(project.getTitle());
        document.setSummary(project.getSummary());
        document.setContent(SearchTextUtils.plainText(
                join(String.join(" ", parseTechStack(project.getTechStack())), project.getContent())));
        document.setSlug(project.getSlug());
        document.setCover(project.getCover());
        document.setCategoryName("作品");
        document.setTags(tagNames(projectTagMapper.selectTagsByProjectId(project.getId())));
        document.setAuthorName("");
        document.setPublishTime(project.getCreateTime());
        document.setViewCount(project.getViewCount() == null ? 0L : project.getViewCount());
        return document;
    }

    private SearchDocument baseDocument(SearchContentType type, Long bizId) {
        SearchDocument document = new SearchDocument();
        document.setId(type.documentId(bizId));
        document.setType(type.name());
        document.setBizId(bizId);
        return document;
    }

    private String categoryName(Long categoryId) {
        if (categoryId == null) {
            return "";
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        return category == null ? "" : category.getName();
    }

    private String authorName(Long authorId) {
        if (authorId == null) {
            return "";
        }
        SysUser user = userMapper.selectById(authorId);
        if (user == null) {
            return "";
        }
        return StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername();
    }

    private List<String> tagNames(List<BlogTag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        return tags.stream()
                .filter(Objects::nonNull)
                .map(BlogTag::getName)
                .filter(StringUtils::hasText)
                .toList();
    }

    private List<String> parseTechStack(String techStack) {
        if (!StringUtils.hasText(techStack)) {
            return List.of();
        }
        return Arrays.stream(techStack.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private String join(String first, String second) {
        if (!StringUtils.hasText(first)) {
            return second == null ? "" : second;
        }
        if (!StringUtils.hasText(second)) {
            return first;
        }
        return first + " " + second;
    }

    private LocalDateTime firstNonNull(LocalDateTime first, LocalDateTime second) {
        return first != null ? first : second;
    }
}

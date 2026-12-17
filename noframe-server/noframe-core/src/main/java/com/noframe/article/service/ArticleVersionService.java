package com.noframe.article.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleCollaborator;
import com.noframe.article.entity.BlogArticleVersion;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.article.mapper.BlogArticleVersionMapper;
import com.noframe.article.vo.ArticleVersionVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.tag.entity.BlogTag;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 文章版本快照：保存、查询与访问控制。
 */
@Service
@RequiredArgsConstructor
public class ArticleVersionService {

    private final BlogArticleVersionMapper versionMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogArticleMapper articleMapper;
    private final BlogArticleCollaboratorMapper collaboratorMapper;
    private final SysUserMapper userMapper;

    /**
     * 记录文章版本；与最新版本内容一致时跳过，避免自动保存产生重复版本。
     */
    @Transactional
    public void record(BlogArticle article, Long editorId, String changeSummary) {
        if (article == null || article.getId() == null) {
            return;
        }
        String tagCsv = currentTagCsv(article.getId());
        BlogArticleVersion latest = latest(article.getId());
        if (latest != null && sameContent(latest, article, tagCsv)) {
            return;
        }
        BlogArticleVersion version = new BlogArticleVersion();
        version.setArticleId(article.getId());
        version.setVersionNo(latest == null ? 1 : latest.getVersionNo() + 1);
        version.setTitle(nullSafe(article.getTitle()));
        version.setSubtitle(nullSafe(article.getSubtitle()));
        version.setSlug(nullSafe(article.getSlug()));
        version.setCover(nullSafe(article.getCover()));
        version.setSummary(nullSafe(article.getSummary()));
        version.setContent(nullSafe(article.getContent()));
        version.setCategoryId(article.getCategoryId());
        version.setTagIds(tagCsv);
        version.setIsTop(article.getIsTop() == null ? 0 : article.getIsTop());
        version.setIsRecommend(article.getIsRecommend() == null ? 0 : article.getIsRecommend());
        version.setSeoTitle(nullSafe(article.getSeoTitle()));
        version.setSeoDescription(nullSafe(article.getSeoDescription()));
        version.setSeoKeywords(nullSafe(article.getSeoKeywords()));
        version.setStatus(article.getStatus() == null ? 0 : article.getStatus());
        version.setReviewStatus(article.getReviewStatus() == null ? 0 : article.getReviewStatus());
        version.setEditorId(editorId);
        version.setChangeSummary(changeSummary == null ? "" : changeSummary);
        versionMapper.insert(version);
    }

    public List<ArticleVersionVO> listForStudio(Long articleId, Long userId) {
        requireStudioAccess(articleId, userId);
        return list(articleId);
    }

    public List<ArticleVersionVO> listForAdmin(Long articleId) {
        requireArticle(articleId);
        return list(articleId);
    }

    public ArticleVersionVO detailForStudio(Long articleId, Long versionId, Long userId) {
        requireStudioAccess(articleId, userId);
        return toVO(requireVersion(articleId, versionId), true);
    }

    public ArticleVersionVO detailForAdmin(Long articleId, Long versionId) {
        requireArticle(articleId);
        return toVO(requireVersion(articleId, versionId), true);
    }

    public BlogArticleVersion requireVersionForStudio(Long articleId, Long versionId, Long userId) {
        requireStudioAccess(articleId, userId);
        return requireVersion(articleId, versionId);
    }

    public BlogArticleVersion requireVersionForAdmin(Long articleId, Long versionId) {
        requireArticle(articleId);
        return requireVersion(articleId, versionId);
    }

    public void deleteByArticle(Long articleId) {
        versionMapper.delete(new LambdaQueryWrapper<BlogArticleVersion>()
                .eq(BlogArticleVersion::getArticleId, articleId));
    }

    public List<Long> parseTagIds(String tagIds) {
        if (!StringUtils.hasText(tagIds)) {
            return List.of();
        }
        return Arrays.stream(tagIds.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(Long::valueOf)
                .distinct()
                .toList();
    }

    private List<ArticleVersionVO> list(Long articleId) {
        return versionMapper.selectList(new LambdaQueryWrapper<BlogArticleVersion>()
                        .eq(BlogArticleVersion::getArticleId, articleId)
                        .orderByDesc(BlogArticleVersion::getVersionNo))
                .stream().map(version -> toVO(version, false)).toList();
    }

    private BlogArticleVersion latest(Long articleId) {
        return versionMapper.selectOne(new LambdaQueryWrapper<BlogArticleVersion>()
                .eq(BlogArticleVersion::getArticleId, articleId)
                .orderByDesc(BlogArticleVersion::getVersionNo)
                .last("LIMIT 1"));
    }

    private BlogArticleVersion requireVersion(Long articleId, Long versionId) {
        BlogArticleVersion version = versionMapper.selectById(versionId);
        if (version == null || !Objects.equals(version.getArticleId(), articleId)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "版本不存在");
        }
        return version;
    }

    private void requireArticle(Long articleId) {
        if (articleMapper.selectById(articleId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
    }

    private void requireStudioAccess(Long articleId, Long userId) {
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        if (Objects.equals(article.getAuthorId(), userId)) {
            return;
        }
        boolean collaborator = collaboratorMapper.exists(new LambdaQueryWrapper<BlogArticleCollaborator>()
                .eq(BlogArticleCollaborator::getArticleId, articleId)
                .eq(BlogArticleCollaborator::getUserId, userId));
        if (!collaborator) {
            throw new BusinessException(ResultCode.FORBIDDEN, "你不是该文章的作者或协作者");
        }
    }

    private String currentTagCsv(Long articleId) {
        return articleTagMapper.selectTagsByArticleId(articleId).stream()
                .map(BlogTag::getId)
                .sorted()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private boolean sameContent(BlogArticleVersion version, BlogArticle article, String tagCsv) {
        return Objects.equals(nullSafe(version.getTitle()), nullSafe(article.getTitle()))
                && Objects.equals(nullSafe(version.getSubtitle()), nullSafe(article.getSubtitle()))
                && Objects.equals(nullSafe(version.getSlug()), nullSafe(article.getSlug()))
                && Objects.equals(nullSafe(version.getCover()), nullSafe(article.getCover()))
                && Objects.equals(nullSafe(version.getSummary()), nullSafe(article.getSummary()))
                && Objects.equals(nullSafe(version.getContent()), nullSafe(article.getContent()))
                && Objects.equals(version.getCategoryId(), article.getCategoryId())
                && Objects.equals(nullSafe(version.getTagIds()), tagCsv)
                && Objects.equals(version.getIsTop(), article.getIsTop() == null ? 0 : article.getIsTop())
                && Objects.equals(version.getIsRecommend(), article.getIsRecommend() == null ? 0 : article.getIsRecommend())
                && Objects.equals(nullSafe(version.getSeoTitle()), nullSafe(article.getSeoTitle()))
                && Objects.equals(nullSafe(version.getSeoDescription()), nullSafe(article.getSeoDescription()))
                && Objects.equals(nullSafe(version.getSeoKeywords()), nullSafe(article.getSeoKeywords()));
    }

    private ArticleVersionVO toVO(BlogArticleVersion version, boolean includeContent) {
        ArticleVersionVO vo = new ArticleVersionVO();
        vo.setId(version.getId());
        vo.setArticleId(version.getArticleId());
        vo.setVersionNo(version.getVersionNo());
        vo.setTitle(version.getTitle());
        vo.setSubtitle(version.getSubtitle());
        vo.setSlug(version.getSlug());
        vo.setCover(version.getCover());
        vo.setSummary(version.getSummary());
        vo.setContent(includeContent ? version.getContent() : null);
        vo.setHasContent(true);
        vo.setCategoryId(version.getCategoryId());
        vo.setTagIds(parseTagIds(version.getTagIds()));
        vo.setIsTop(version.getIsTop());
        vo.setIsRecommend(version.getIsRecommend());
        vo.setSeoTitle(version.getSeoTitle());
        vo.setSeoDescription(version.getSeoDescription());
        vo.setSeoKeywords(version.getSeoKeywords());
        vo.setStatus(version.getStatus());
        vo.setReviewStatus(version.getReviewStatus());
        vo.setEditorId(version.getEditorId());
        if (version.getEditorId() != null) {
            SysUser editor = userMapper.selectById(version.getEditorId());
            if (editor != null) {
                vo.setEditorName(StringUtils.hasText(editor.getNickname())
                        ? editor.getNickname() : editor.getUsername());
            }
        }
        vo.setChangeSummary(version.getChangeSummary());
        vo.setCreateTime(version.getCreateTime());
        return vo;
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}

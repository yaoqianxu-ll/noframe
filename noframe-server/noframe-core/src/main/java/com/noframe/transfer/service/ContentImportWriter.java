package com.noframe.transfer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.service.ArticleVersionService;
import com.noframe.note.dto.NoteRequest;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.note.service.NoteService;
import com.noframe.transfer.dto.ImportedContent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 导入落库：每个 Markdown 文件单独一个事务。
 *
 * <p>批次导入允许部分成功，因此不适合把整批文件放在同一个事务里；
 * 单文件事务可以保证「写入草稿 + 记录版本」的原子性，同时让失败文件不影响其它文件。</p>
 */
@Service
@RequiredArgsConstructor
public class ContentImportWriter {

    private static final String IMPORT_REMARK = "导入草稿";

    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;
    private final NoteService noteService;
    private final ArticleVersionService articleVersionService;

    /**
     * 创建草稿文章：status = 0、review_status = 0（未提交审核），作者为导入用户。
     */
    @Transactional
    public Long createDraftArticle(ImportedContent content, Long authorId) {
        BlogArticle article = new BlogArticle();
        article.setTitle(content.title());
        article.setSubtitle("");
        article.setSlug(uniqueArticleSlug(content.slugBase()));
        article.setCover("");
        article.setSummary(content.summary());
        article.setContent(content.content());
        article.setSeriesSort(0);
        article.setAuthorId(authorId);
        article.setStatus(0);
        article.setReviewStatus(0);
        article.setReviewRemark("");
        article.setIsTop(0);
        article.setIsRecommend(0);
        article.setViewCount(0L);
        article.setLikeCount(0L);
        article.setFavoriteCount(0L);
        article.setCommentCount(0L);
        article.setReadCount(0L);
        article.setTotalReadSeconds(0L);
        article.setCompleteReadCount(0L);
        article.setSeoTitle("");
        article.setSeoDescription("");
        article.setSeoKeywords("");
        article.setPublishLocation("");
        articleMapper.insert(article);
        articleVersionService.record(article, authorId, IMPORT_REMARK);
        return article.getId();
    }

    /**
     * 创建草稿笔记：复用 {@link NoteService} 的落库流程，保留笔记双链关系。
     *
     * <p>BlogNote 没有作者字段，因此导入笔记只对管理员开放（校验在调用方完成）。</p>
     */
    @Transactional
    public Long createDraftNote(ImportedContent content) {
        NoteRequest request = new NoteRequest();
        request.setTitle(content.title());
        request.setSlug(uniqueNoteSlug(content.slugBase()));
        request.setSummary(content.summary());
        request.setContent(content.content());
        request.setStatus(0);
        return noteService.create(request).getId();
    }

    private String uniqueArticleSlug(String source) {
        String base = StringUtils.hasText(source) ? source.trim() : "imported";
        String candidate = base;
        int suffix = 1;
        while (articleMapper.exists(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, candidate))) {
            suffix++;
            candidate = base + "-" + suffix;
        }
        return candidate;
    }

    private String uniqueNoteSlug(String source) {
        String base = StringUtils.hasText(source) ? source.trim() : "imported";
        String candidate = base;
        int suffix = 1;
        while (noteMapper.exists(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getSlug, candidate))) {
            suffix++;
            candidate = base + "-" + suffix;
        }
        return candidate;
    }
}

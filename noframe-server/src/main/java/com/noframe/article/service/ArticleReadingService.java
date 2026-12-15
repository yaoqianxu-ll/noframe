package com.noframe.article.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.dto.ArticleReadRequest;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleReadLog;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleReadLogMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 文章阅读行为统计。
 */
@Service
@RequiredArgsConstructor
public class ArticleReadingService {

    private final BlogArticleReadLogMapper readLogMapper;
    private final BlogArticleMapper articleMapper;

    @Transactional
    public void record(Long articleId, ArticleReadRequest request, Long userId) {
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null || article.getStatus() == null || article.getStatus() != 1
                || article.getReviewStatus() == null || article.getReviewStatus() != 2) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        String sessionId = request.getSessionId().trim();
        if (readLogMapper.exists(new LambdaQueryWrapper<BlogArticleReadLog>()
                .eq(BlogArticleReadLog::getArticleId, articleId)
                .eq(BlogArticleReadLog::getSessionId, sessionId))) {
            return;
        }
        int duration = Math.max(0, Math.min(86400, request.getDurationSeconds()));
        int progress = Math.max(0, Math.min(100, request.getProgress()));
        int completed = progress >= 90 ? 1 : 0;
        BlogArticleReadLog log = new BlogArticleReadLog();
        log.setArticleId(articleId);
        log.setUserId(userId);
        log.setSessionId(sessionId);
        log.setDurationSeconds(duration);
        log.setProgress(progress);
        log.setCompleted(completed);
        try {
            readLogMapper.insert(log);
        } catch (DuplicateKeyException e) {
            return;
        }
        articleMapper.recordReading(articleId, duration, completed);
    }
}

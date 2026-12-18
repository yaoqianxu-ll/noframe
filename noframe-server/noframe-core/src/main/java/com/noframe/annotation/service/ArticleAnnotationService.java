package com.noframe.annotation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.annotation.dto.AnnotationNoteRequest;
import com.noframe.annotation.dto.AnnotationRequest;
import com.noframe.annotation.entity.BlogArticleAnnotation;
import com.noframe.annotation.mapper.BlogArticleAnnotationMapper;
import com.noframe.annotation.vo.AnnotationVO;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 文章划线批注服务：批注仅本人可见，所有读写都按 userId 归属校验。
 */
@Service
@RequiredArgsConstructor
public class ArticleAnnotationService {

    private final BlogArticleAnnotationMapper annotationMapper;
    private final BlogArticleMapper articleMapper;

    /**
     * 当前用户在某篇文章下的批注列表，按正文位置升序。
     */
    public List<AnnotationVO> listByArticle(Long userId, Long articleId) {
        List<BlogArticleAnnotation> list = annotationMapper.selectList(
                new LambdaQueryWrapper<BlogArticleAnnotation>()
                        .eq(BlogArticleAnnotation::getUserId, userId)
                        .eq(BlogArticleAnnotation::getArticleId, articleId)
                        .orderByAsc(BlogArticleAnnotation::getStartOffset)
                        .orderByAsc(BlogArticleAnnotation::getId));
        return list.stream().map(this::toVO).toList();
    }

    /**
     * 新建划线批注：文章须存在，选区区间须合法（endOffset > startOffset）。
     */
    @Transactional
    public AnnotationVO create(Long userId, Long articleId, AnnotationRequest request) {
        if (articleMapper.selectById(articleId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        if (request.getEndOffset() <= request.getStartOffset()) {
            throw new BusinessException("选区区间不合法");
        }

        BlogArticleAnnotation annotation = new BlogArticleAnnotation();
        annotation.setArticleId(articleId);
        annotation.setUserId(userId);
        annotation.setQuote(request.getQuote().trim());
        annotation.setStartOffset(request.getStartOffset());
        annotation.setEndOffset(request.getEndOffset());
        annotation.setNote(normalizeNote(request.getNote()));
        annotationMapper.insert(annotation);
        return toVO(annotation);
    }

    /**
     * 修改批注内容（仅本人）。
     */
    @Transactional
    public AnnotationVO updateNote(Long userId, Long id, AnnotationNoteRequest request) {
        BlogArticleAnnotation annotation = getOwned(userId, id);
        String note = normalizeNote(request.getNote());
        annotationMapper.update(null, new LambdaUpdateWrapper<BlogArticleAnnotation>()
                .eq(BlogArticleAnnotation::getId, id)
                .eq(BlogArticleAnnotation::getUserId, userId)
                .set(BlogArticleAnnotation::getNote, note));
        annotation.setNote(note);
        return toVO(annotationMapper.selectById(annotation.getId()));
    }

    /**
     * 删除批注（仅本人）。
     */
    @Transactional
    public void delete(Long userId, Long id) {
        getOwned(userId, id);
        annotationMapper.delete(new LambdaQueryWrapper<BlogArticleAnnotation>()
                .eq(BlogArticleAnnotation::getId, id)
                .eq(BlogArticleAnnotation::getUserId, userId));
    }

    /**
     * 读取批注并校验归属当前用户：不存在抛 NOT_FOUND，非本人抛 FORBIDDEN。
     */
    private BlogArticleAnnotation getOwned(Long userId, Long id) {
        BlogArticleAnnotation annotation = annotationMapper.selectById(id);
        if (annotation == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "批注不存在");
        }
        if (!annotation.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该批注");
        }
        return annotation;
    }

    /**
     * 批注内容归一化：空白视为纯划线（null）。
     */
    private String normalizeNote(String note) {
        if (!StringUtils.hasText(note)) {
            return null;
        }
        return note.trim();
    }

    private AnnotationVO toVO(BlogArticleAnnotation annotation) {
        AnnotationVO vo = new AnnotationVO();
        vo.setId(annotation.getId());
        vo.setArticleId(annotation.getArticleId());
        vo.setQuote(annotation.getQuote());
        vo.setStartOffset(annotation.getStartOffset());
        vo.setEndOffset(annotation.getEndOffset());
        vo.setNote(annotation.getNote());
        vo.setCreateTime(annotation.getCreateTime());
        vo.setUpdateTime(annotation.getUpdateTime());
        return vo;
    }
}

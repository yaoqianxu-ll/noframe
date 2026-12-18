package com.noframe.snippet.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.snippet.dto.SnippetRequest;
import com.noframe.snippet.entity.BlogSnippet;
import com.noframe.snippet.mapper.BlogSnippetMapper;
import com.noframe.snippet.vo.SnippetVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 代码片段服务：前台按语言筛选浏览公开片段，后台维护全部片段。
 */
@Service
@RequiredArgsConstructor
public class SnippetService {

    private final BlogSnippetMapper snippetMapper;

    /**
     * 前台片段分页：仅返回公开片段，支持语言精确筛选与关键词模糊搜索。
     */
    public PageResult<SnippetVO> pagePublic(long page, long pageSize, String language, String keyword) {
        LambdaQueryWrapper<BlogSnippet> wrapper = new LambdaQueryWrapper<BlogSnippet>()
                .eq(BlogSnippet::getIsPublic, 1)
                .orderByDesc(BlogSnippet::getUpdateTime)
                .orderByDesc(BlogSnippet::getId);
        applyFilters(wrapper, language, keyword);
        Page<BlogSnippet> result = snippetMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    /**
     * 前台公开片段出现过的语言列表（去重，按字母排序）。
     */
    public List<String> listPublicLanguages() {
        List<BlogSnippet> rows = snippetMapper.selectList(new LambdaQueryWrapper<BlogSnippet>()
                .select(BlogSnippet::getLanguage)
                .eq(BlogSnippet::getIsPublic, 1)
                .groupBy(BlogSnippet::getLanguage)
                .orderByAsc(BlogSnippet::getLanguage));
        return rows.stream()
                .map(BlogSnippet::getLanguage)
                .filter(StringUtils::hasText)
                .toList();
    }

    /**
     * 前台公开片段详情：非公开或不存在均返回 404。
     */
    public SnippetVO publicDetail(Long id) {
        BlogSnippet snippet = snippetMapper.selectById(id);
        if (snippet == null || snippet.getIsPublic() == null || snippet.getIsPublic() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "代码片段不存在");
        }
        return toVO(snippet);
    }

    /**
     * 后台片段分页：不区分是否公开。
     */
    public PageResult<SnippetVO> pageAdmin(long page, long pageSize, String language, String keyword) {
        LambdaQueryWrapper<BlogSnippet> wrapper = new LambdaQueryWrapper<BlogSnippet>()
                .orderByDesc(BlogSnippet::getUpdateTime)
                .orderByDesc(BlogSnippet::getId);
        applyFilters(wrapper, language, keyword);
        Page<BlogSnippet> result = snippetMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    @Transactional
    public SnippetVO create(SnippetRequest request) {
        BlogSnippet snippet = new BlogSnippet();
        apply(snippet, request);
        snippetMapper.insert(snippet);
        return toVO(snippet);
    }

    @Transactional
    public SnippetVO update(Long id, SnippetRequest request) {
        BlogSnippet snippet = getOrThrow(id);
        apply(snippet, request);
        snippetMapper.updateById(snippet);
        return toVO(snippet);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        snippetMapper.deleteById(id);
    }

    private BlogSnippet getOrThrow(Long id) {
        BlogSnippet snippet = snippetMapper.selectById(id);
        if (snippet == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "代码片段不存在");
        }
        return snippet;
    }

    private void applyFilters(LambdaQueryWrapper<BlogSnippet> wrapper, String language, String keyword) {
        if (StringUtils.hasText(language)) {
            wrapper.eq(BlogSnippet::getLanguage, language.trim());
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogSnippet::getTitle, value)
                    .or().like(BlogSnippet::getDescription, value)
                    .or().like(BlogSnippet::getTags, value));
        }
    }

    private void apply(BlogSnippet snippet, SnippetRequest request) {
        snippet.setTitle(request.getTitle().trim());
        snippet.setDescription(StringUtils.hasText(request.getDescription())
                ? request.getDescription().trim() : null);
        snippet.setLanguage(request.getLanguage().trim());
        snippet.setCode(request.getCode());
        snippet.setTags(StringUtils.hasText(request.getTags()) ? request.getTags().trim() : null);
        if (request.getIsPublic() != null) {
            snippet.setIsPublic(request.getIsPublic() ? 1 : 0);
        } else if (snippet.getIsPublic() == null) {
            snippet.setIsPublic(1);
        }
    }

    private SnippetVO toVO(BlogSnippet snippet) {
        SnippetVO vo = new SnippetVO();
        vo.setId(snippet.getId());
        vo.setTitle(snippet.getTitle());
        vo.setDescription(snippet.getDescription());
        vo.setLanguage(snippet.getLanguage());
        vo.setTags(snippet.getTags());
        vo.setCode(snippet.getCode());
        vo.setIsPublic(snippet.getIsPublic() != null && snippet.getIsPublic() == 1);
        vo.setCreateTime(snippet.getCreateTime());
        vo.setUpdateTime(snippet.getUpdateTime());
        return vo;
    }
}

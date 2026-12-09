package com.noframe.laboratory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.laboratory.dto.LabRequest;
import com.noframe.laboratory.entity.BlogLab;
import com.noframe.laboratory.mapper.BlogLabMapper;
import com.noframe.laboratory.vo.LabVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

/**
 * 实验室项目服务。
 */
@Service
@RequiredArgsConstructor
public class LabService {

    private final BlogLabMapper labMapper;

    public PageResult<LabVO> pagePublic(long page, long pageSize, String category) {
        LambdaQueryWrapper<BlogLab> wrapper = new LambdaQueryWrapper<BlogLab>()
                .eq(BlogLab::getStatus, 1)
                .orderByAsc(BlogLab::getSort)
                .orderByDesc(BlogLab::getId);
        if (StringUtils.hasText(category)) {
            wrapper.eq(BlogLab::getCategory, category);
        }
        Page<BlogLab> result = labMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(lab -> toVO(lab, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public LabVO publicDetailBySlug(String slug) {
        BlogLab lab = labMapper.selectOne(new LambdaQueryWrapper<BlogLab>().eq(BlogLab::getSlug, slug));
        if (lab == null || lab.getStatus() == null || lab.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "实验项目不存在或未发布");
        }
        labMapper.update(null, new LambdaUpdateWrapper<BlogLab>()
                .eq(BlogLab::getId, lab.getId())
                .setSql("view_count = view_count + 1"));
        lab.setViewCount((lab.getViewCount() == null ? 0 : lab.getViewCount()) + 1);
        return toVO(lab, true);
    }

    public PageResult<LabVO> pageAdmin(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<BlogLab> wrapper = new LambdaQueryWrapper<BlogLab>()
                .orderByAsc(BlogLab::getSort)
                .orderByDesc(BlogLab::getUpdateTime);
        if (status != null) {
            wrapper.eq(BlogLab::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogLab::getTitle, keyword.trim());
        }
        Page<BlogLab> result = labMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(lab -> toVO(lab, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public LabVO adminDetail(Long id) {
        return toVO(getOrThrow(id), true);
    }

    public LabVO create(LabRequest request) {
        BlogLab lab = new BlogLab();
        apply(lab, request);
        lab.setViewCount(0L);
        if (lab.getStatus() == null) {
            lab.setStatus(0);
        }
        labMapper.insert(lab);
        return toVO(lab, true);
    }

    public LabVO update(Long id, LabRequest request) {
        BlogLab lab = getOrThrow(id);
        apply(lab, request);
        labMapper.updateById(lab);
        return toVO(lab, true);
    }

    public void delete(Long id) {
        getOrThrow(id);
        labMapper.deleteById(id);
    }

    public void updateStatus(Long id, Integer status) {
        getOrThrow(id);
        labMapper.update(null, new LambdaUpdateWrapper<BlogLab>()
                .eq(BlogLab::getId, id)
                .set(BlogLab::getStatus, status));
    }

    private void apply(BlogLab lab, LabRequest request) {
        lab.setTitle(request.getTitle().trim());
        lab.setSummary(request.getSummary() == null ? "" : request.getSummary());
        lab.setCover(request.getCover() == null ? "" : request.getCover());
        lab.setContent(request.getContent() == null ? "" : request.getContent());
        lab.setCategory(request.getCategory() == null ? "" : request.getCategory());
        lab.setTechStack(request.getTechStack() == null ? "" :
                String.join(",", request.getTechStack().stream().filter(StringUtils::hasText).map(String::trim).toList()));
        lab.setDemoUrl(request.getDemoUrl() == null ? "" : request.getDemoUrl());
        lab.setSort(request.getSort() == null ? 0 : request.getSort());
        if (request.getStatus() != null) {
            lab.setStatus(request.getStatus());
        }
        if (lab.getId() == null) {
            lab.setSlug(SlugUtils.resolve(request.getSlug(), "lab"));
        } else if (StringUtils.hasText(request.getSlug())) {
            lab.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(lab.getSlug(), lab.getId());
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogLab> wrapper = new LambdaQueryWrapper<BlogLab>().eq(BlogLab::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogLab::getId, excludeId);
        }
        if (labMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "实验项目 Slug 已存在");
        }
    }

    private BlogLab getOrThrow(Long id) {
        BlogLab lab = labMapper.selectById(id);
        if (lab == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "实验项目不存在");
        }
        return lab;
    }

    private LabVO toVO(BlogLab lab, boolean includeContent) {
        LabVO vo = new LabVO();
        vo.setId(lab.getId());
        vo.setTitle(lab.getTitle());
        vo.setSlug(lab.getSlug());
        vo.setSummary(lab.getSummary());
        vo.setCover(lab.getCover());
        vo.setContent(includeContent ? lab.getContent() : null);
        vo.setCategory(lab.getCategory());
        vo.setTechStack(parseTechStack(lab.getTechStack()));
        vo.setDemoUrl(lab.getDemoUrl());
        vo.setStatus(lab.getStatus());
        vo.setSort(lab.getSort());
        vo.setViewCount(lab.getViewCount());
        vo.setCreateTime(lab.getCreateTime());
        vo.setUpdateTime(lab.getUpdateTime());
        return vo;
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
}

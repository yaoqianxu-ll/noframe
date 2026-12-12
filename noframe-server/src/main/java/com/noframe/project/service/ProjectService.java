package com.noframe.project.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.project.dto.ProjectRequest;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.entity.BlogProjectTag;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.project.mapper.BlogProjectTagMapper;
import com.noframe.project.vo.ProjectVO;
import com.noframe.search.enums.SearchContentType;
import com.noframe.search.service.SearchIndexService;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.tag.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 作品服务。
 */
@Service
@RequiredArgsConstructor
public class ProjectService {

    private final BlogProjectMapper projectMapper;
    private final BlogProjectTagMapper projectTagMapper;
    private final BlogTagMapper tagMapper;
    private final SearchIndexService searchIndexService;

    public PageResult<ProjectVO> pagePublic(long page, long pageSize, Boolean featured) {
        LambdaQueryWrapper<BlogProject> wrapper = publicWrapper(featured);
        Page<BlogProject> result = projectMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(project -> toVO(project, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public List<ProjectVO> featured() {
        return projectMapper.selectList(publicWrapper(true)).stream()
                .map(project -> toVO(project, false)).toList();
    }

    public ProjectVO publicDetailBySlug(String slug) {
        BlogProject project = projectMapper.selectOne(new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getSlug, slug));
        if (project == null || project.getStatus() == null || project.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在或未发布");
        }
        projectMapper.incrementViewCount(project.getId());
        project.setViewCount((project.getViewCount() == null ? 0 : project.getViewCount()) + 1);
        return toVO(project, true);
    }

    public PageResult<ProjectVO> pageAdmin(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<BlogProject> wrapper = new LambdaQueryWrapper<BlogProject>()
                .orderByAsc(BlogProject::getSort)
                .orderByDesc(BlogProject::getUpdateTime);
        if (status != null) {
            wrapper.eq(BlogProject::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogProject::getTitle, keyword.trim());
        }
        Page<BlogProject> result = projectMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(project -> toVO(project, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public ProjectVO adminDetail(Long id) {
        return toVO(getOrThrow(id), true);
    }

    @Transactional
    public ProjectVO create(ProjectRequest request) {
        BlogProject project = new BlogProject();
        apply(project, request);
        project.setViewCount(0L);
        if (project.getStatus() == null) {
            project.setStatus(0);
        }
        projectMapper.insert(project);
        saveTags(project.getId(), request.getTagIds());
        searchIndexService.syncProjectAfterCommit(project.getId());
        return toVO(project, true);
    }

    @Transactional
    public ProjectVO update(Long id, ProjectRequest request) {
        BlogProject project = getOrThrow(id);
        apply(project, request);
        projectMapper.updateById(project);
        saveTags(id, request.getTagIds());
        searchIndexService.syncProjectAfterCommit(id);
        return toVO(project, true);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        projectTagMapper.delete(new LambdaQueryWrapper<BlogProjectTag>()
                .eq(BlogProjectTag::getProjectId, id));
        projectMapper.deleteById(id);
        searchIndexService.removeAfterCommit(SearchContentType.PROJECT, id);
    }

    public void updateStatus(Long id, Integer status) {
        getOrThrow(id);
        projectMapper.update(null, new LambdaUpdateWrapper<BlogProject>()
                .eq(BlogProject::getId, id)
                .set(BlogProject::getStatus, status));
        searchIndexService.syncProjectAfterCommit(id);
    }

    private LambdaQueryWrapper<BlogProject> publicWrapper(Boolean featured) {
        LambdaQueryWrapper<BlogProject> wrapper = new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getStatus, 1);
        if (featured != null) {
            wrapper.eq(BlogProject::getIsFeatured, featured ? 1 : 0);
        }
        wrapper.orderByDesc(BlogProject::getIsFeatured)
                .orderByAsc(BlogProject::getSort)
                .orderByDesc(BlogProject::getId);
        return wrapper;
    }

    private void apply(BlogProject project, ProjectRequest request) {
        project.setTitle(request.getTitle().trim());
        project.setSummary(request.getSummary() == null ? "" : request.getSummary());
        project.setCover(request.getCover() == null ? "" : request.getCover());
        project.setContent(request.getContent() == null ? "" : request.getContent());
        project.setTechStack(request.getTechStack() == null ? "" :
                String.join(",", request.getTechStack().stream().filter(StringUtils::hasText).map(String::trim).toList()));
        project.setGithubUrl(request.getGithubUrl() == null ? "" : request.getGithubUrl());
        project.setDemoUrl(request.getDemoUrl() == null ? "" : request.getDemoUrl());
        project.setIsFeatured(request.getIsFeatured() == null ? 0 : request.getIsFeatured());
        project.setSort(request.getSort() == null ? 0 : request.getSort());
        if (request.getStatus() != null) {
            project.setStatus(request.getStatus());
        }
        if (project.getId() == null) {
            project.setSlug(SlugUtils.resolve(request.getSlug(), "project"));
        } else if (StringUtils.hasText(request.getSlug())) {
            project.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(project.getSlug(), project.getId());
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogProject> wrapper = new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogProject::getId, excludeId);
        }
        if (projectMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "作品 Slug 已存在");
        }
    }

    private void saveTags(Long projectId, List<Long> tagIds) {
        projectTagMapper.delete(new LambdaQueryWrapper<BlogProjectTag>()
                .eq(BlogProjectTag::getProjectId, projectId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        tagIds.stream().filter(Objects::nonNull).distinct().forEach(tagId -> {
            if (tagMapper.selectById(tagId) == null) {
                return;
            }
            BlogProjectTag relation = new BlogProjectTag();
            relation.setProjectId(projectId);
            relation.setTagId(tagId);
            projectTagMapper.insert(relation);
        });
    }

    private BlogProject getOrThrow(Long id) {
        BlogProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        return project;
    }

    private ProjectVO toVO(BlogProject project, boolean includeContent) {
        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setTitle(project.getTitle());
        vo.setSlug(project.getSlug());
        vo.setSummary(project.getSummary());
        vo.setCover(project.getCover());
        vo.setContent(includeContent ? project.getContent() : null);
        vo.setTechStack(parseTechStack(project.getTechStack()));
        vo.setTags(projectTagMapper.selectTagsByProjectId(project.getId()).stream().map(this::toTagVO).toList());
        vo.setGithubUrl(project.getGithubUrl());
        vo.setDemoUrl(project.getDemoUrl());
        vo.setStatus(project.getStatus());
        vo.setIsFeatured(project.getIsFeatured());
        vo.setSort(project.getSort());
        vo.setViewCount(project.getViewCount());
        vo.setCreateTime(project.getCreateTime());
        vo.setUpdateTime(project.getUpdateTime());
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

    private TagVO toTagVO(BlogTag tag) {
        TagVO vo = new TagVO();
        vo.setId(tag.getId());
        vo.setName(tag.getName());
        vo.setSlug(tag.getSlug());
        return vo;
    }
}

package com.noframe.laboratory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.laboratory.dto.LabDemoConfig;
import com.noframe.laboratory.dto.LabRequest;
import com.noframe.laboratory.entity.BlogLab;
import com.noframe.laboratory.mapper.BlogLabMapper;
import com.noframe.laboratory.vo.LabDemoVO;
import com.noframe.laboratory.vo.LabVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 实验室项目服务，包含可玩化配置的校验与序列化。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LabService {

    public static final String RUNTIME_EXTERNAL = "EXTERNAL";
    public static final String RUNTIME_HTML = "HTML";
    public static final String RUNTIME_WASM = "WASM";

    /** 允许在沙箱中加载的 CDN 依赖，键与前端保持一致。 */
    private static final Set<String> ALLOWED_DEPENDENCIES =
            Set.of("p5", "three", "d3", "chartjs", "matter");
    private static final Set<String> ALLOWED_PARAM_TYPES =
            Set.of("range", "number", "text", "select", "checkbox", "color");
    private static final Set<String> ALLOWED_EXECUTIONS = Set.of("worker", "main");
    private static final Pattern PARAM_KEY = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,39}");
    private static final int MAX_DEMO_CONFIG_CHARS = 262_144;
    private static final int MAX_HTML_CHARS = 120_000;
    private static final int MAX_CSS_CHARS = 60_000;
    private static final int MAX_JS_CHARS = 120_000;
    private static final int MAX_PARAMS = 20;
    private static final int MAX_OPTIONS = 30;
    private static final int MIN_HEIGHT = 220;
    private static final int MAX_HEIGHT = 760;
    private static final int MIN_TIMEOUT_MS = 1_000;
    private static final int MAX_TIMEOUT_MS = 15_000;

    private final BlogLabMapper labMapper;
    private final ObjectMapper objectMapper;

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
        labMapper.incrementViewCount(lab.getId());
        lab.setViewCount((lab.getViewCount() == null ? 0 : lab.getViewCount()) + 1);
        return toVO(lab, true);
    }

    public LabDemoVO publicDemoBySlug(String slug) {
        BlogLab lab = labMapper.selectOne(new LambdaQueryWrapper<BlogLab>().eq(BlogLab::getSlug, slug));
        if (lab == null || lab.getStatus() == null || lab.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "实验项目不存在或未发布");
        }
        LabDemoVO vo = new LabDemoVO();
        vo.setId(lab.getId());
        vo.setSlug(lab.getSlug());
        vo.setTitle(lab.getTitle());
        vo.setSummary(lab.getSummary());
        vo.setRuntime(normalizeRuntime(lab.getRuntime()));
        vo.setDemo(parseDemo(lab.getDemoConfig()));
        vo.setUpdateTime(lab.getUpdateTime());
        return vo;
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
        String runtime = normalizeRuntime(request.getRuntime());
        lab.setRuntime(runtime);
        lab.setDemoConfig(RUNTIME_EXTERNAL.equals(runtime)
                ? null : writeDemo(validateDemo(runtime, request.getDemo())));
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

    private String normalizeRuntime(String runtime) {
        if (!StringUtils.hasText(runtime)) {
            return RUNTIME_EXTERNAL;
        }
        String value = runtime.trim().toUpperCase(Locale.ROOT);
        if (!RUNTIME_EXTERNAL.equals(value) && !RUNTIME_HTML.equals(value) && !RUNTIME_WASM.equals(value)) {
            throw new BusinessException("运行方式不正确");
        }
        return value;
    }

    /**
     * 校验并规范化可玩化配置：大小、依赖白名单、参数、超时与 WASM 地址。
     * 代码本身在浏览器 sandbox iframe 中执行，不在服务端运行。
     */
    private LabDemoConfig validateDemo(String runtime, LabDemoConfig demo) {
        LabDemoConfig config = demo == null ? new LabDemoConfig() : demo;
        String execution = StringUtils.hasText(config.getExecution())
                ? config.getExecution().trim().toLowerCase(Locale.ROOT) : "worker";
        if (!ALLOWED_EXECUTIONS.contains(execution)) {
            throw new BusinessException("执行方式只能是 worker 或 main");
        }
        config.setExecution(execution);
        checkLength(config.getHtml(), MAX_HTML_CHARS, "HTML");
        checkLength(config.getCss(), MAX_CSS_CHARS, "CSS");
        checkLength(config.getJs(), MAX_JS_CHARS, "JS");
        checkLength(config.getWasmUrl(), 500, "WASM 地址");

        if (RUNTIME_HTML.equals(runtime)) {
            if (!StringUtils.hasText(config.getHtml()) && !StringUtils.hasText(config.getJs())) {
                throw new BusinessException("HTML 实验至少需要提供 HTML 或 JS");
            }
            if (!StringUtils.hasText(config.getHtml())) {
                config.setHtml("<div id=\"root\"></div>");
            }
            config.setWasmUrl("");
        } else if (RUNTIME_WASM.equals(runtime)) {
            if (!StringUtils.hasText(config.getWasmUrl())) {
                throw new BusinessException("WASM 实验需要填写 wasm 文件地址");
            }
            validateHttpUrl(config.getWasmUrl(), "WASM 地址");
            if (!StringUtils.hasText(config.getJs())) {
                throw new BusinessException("WASM 实验需要提供 JavaScript 胶水代码");
            }
            if (!StringUtils.hasText(config.getHtml())) {
                config.setHtml("<div id=\"root\"></div>");
            }
        }

        List<String> dependencies = new ArrayList<>();
        if (config.getDependencies() != null) {
            for (String dependency : config.getDependencies()) {
                if (!StringUtils.hasText(dependency)) {
                    continue;
                }
                String value = dependency.trim().toLowerCase(Locale.ROOT);
                if (!ALLOWED_DEPENDENCIES.contains(value)) {
                    throw new BusinessException("不支持的实验依赖：" + dependency);
                }
                dependencies.add(value);
            }
        }
        config.setDependencies(new ArrayList<>(new LinkedHashSet<>(dependencies)));

        List<LabDemoConfig.Param> params = new ArrayList<>();
        if (config.getParams() != null) {
            if (config.getParams().size() > MAX_PARAMS) {
                throw new BusinessException("实验参数不能超过 " + MAX_PARAMS + " 个");
            }
            Set<String> keys = new LinkedHashSet<>();
            for (LabDemoConfig.Param param : config.getParams()) {
                if (param == null) {
                    continue;
                }
                String key = param.getKey() == null ? "" : param.getKey().trim();
                if (!PARAM_KEY.matcher(key).matches()) {
                    throw new BusinessException("参数 key 只能包含字母、数字与下划线，且不能以数字开头：" + key);
                }
                if (!keys.add(key)) {
                    throw new BusinessException("参数 key 重复：" + key);
                }
                String type = StringUtils.hasText(param.getType())
                        ? param.getType().trim().toLowerCase(Locale.ROOT) : "text";
                if (!ALLOWED_PARAM_TYPES.contains(type)) {
                    throw new BusinessException("不支持的参数类型：" + type);
                }
                if (param.getLabel() == null || param.getLabel().isBlank()) {
                    param.setLabel(key);
                }
                if (param.getLabel().length() > 40) {
                    throw new BusinessException("参数名称不能超过 40 个字符");
                }
                if (param.getOptions() != null && param.getOptions().size() > MAX_OPTIONS) {
                    throw new BusinessException("select 参数选项不能超过 " + MAX_OPTIONS + " 个");
                }
                if ("select".equals(type) && (param.getOptions() == null || param.getOptions().isEmpty())) {
                    throw new BusinessException("select 参数需要提供选项：" + key);
                }
                param.setKey(key);
                param.setType(type);
                if (param.getOptions() != null) {
                    param.setOptions(param.getOptions().stream()
                            .filter(StringUtils::hasText).map(String::trim).limit(MAX_OPTIONS).toList());
                }
                params.add(param);
            }
        }
        config.setParams(params);
        config.setHeight(clamp(config.getHeight() == null ? 360 : config.getHeight(), MIN_HEIGHT, MAX_HEIGHT));
        config.setTimeoutMs(clamp(config.getTimeoutMs() == null ? 5_000 : config.getTimeoutMs(),
                MIN_TIMEOUT_MS, MAX_TIMEOUT_MS));
        try {
            if (objectMapper.writeValueAsString(config).length() > MAX_DEMO_CONFIG_CHARS) {
                throw new BusinessException("可玩化配置过大，请拆分代码或资源");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("可玩化配置序列化失败");
        }
        return config;
    }

    private void checkLength(String value, int max, String label) {
        if (value != null && value.length() > max) {
            throw new BusinessException(label + "不能超过 " + max + " 个字符");
        }
    }

    private void validateHttpUrl(String value, String label) {
        try {
            URI uri = URI.create(value.trim());
            if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new BusinessException(label + "必须是 http(s) 地址");
            }
            if (!StringUtils.hasText(uri.getHost())) {
                throw new BusinessException(label + "格式不正确");
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessException(label + "格式不正确");
        }
    }

    private String writeDemo(LabDemoConfig demo) {
        try {
            return objectMapper.writeValueAsString(demo);
        } catch (Exception e) {
            throw new BusinessException("可玩化配置序列化失败");
        }
    }

    private LabDemoConfig parseDemo(String json) {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        try {
            return objectMapper.readValue(json, LabDemoConfig.class);
        } catch (Exception e) {
            log.warn("实验室可玩化配置解析失败: {}", e.getMessage());
            return null;
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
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
        vo.setRuntime(normalizeRuntime(lab.getRuntime()));
        vo.setDemo(includeContent ? parseDemo(lab.getDemoConfig()) : null);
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

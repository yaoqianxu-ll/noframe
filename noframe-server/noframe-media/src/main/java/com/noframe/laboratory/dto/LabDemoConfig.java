package com.noframe.laboratory.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 实验室可玩化配置。
 *
 * <p>代码在浏览器 sandbox iframe 中执行；后端只负责大小、依赖白名单、参数与超时校验。</p>
 */
@Data
@Schema(description = "实验室可玩化配置")
public class LabDemoConfig {

    /** 执行方式：worker（默认，独立线程，支持 OffscreenCanvas）/ main（iframe 主线程，可操作 DOM） */
    private String execution;

    /** HTML 运行模式的页面结构 */
    private String html;

    /** 样式 */
    private String css;

    /** HTML 模式的脚本；WASM 模式的胶水脚本 */
    private String js;

    /** WASM 文件地址（仅 WASM 模式） */
    private String wasmUrl;

    /** 允许的 CDN 依赖键：p5 / three / d3 / chartjs / matter */
    private List<String> dependencies;

    /** 访客可调参数 */
    private List<Param> params;

    /** 预览高度（px），后端限制 220-760 */
    private Integer height;

    /** 单次运行超时（毫秒），后端限制 1000-15000 */
    private Integer timeoutMs;

    @Data
    @Schema(description = "实验参数")
    public static class Param {

        /** 参数键，会注入 window.__LAB_PARAMS__ */
        private String key;

        private String label;

        /** range / number / text / select / checkbox / color */
        private String type;

        @JsonAlias("default")
        private Object defaultValue;

        private Double min;

        private Double max;

        private Double step;

        /** select 选项 */
        private List<String> options;
    }
}

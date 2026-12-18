package com.noframe.og;

/**
 * 分享图渲染入参，纯数据载体，便于单独测试 {@link OgImageService#render(OgImageRequest)}。
 *
 * @param title    主标题（必填，为空时回退到站点名）
 * @param summary  摘要 / 副标题（最多两行，可为空）
 * @param author   作者昵称（可为空）
 * @param date     日期，已格式化为 yyyy.MM.dd（可为空）
 * @param category 分类名（可为空，非空时渲染为右下角角标）
 * @param siteName 站点名（为空时使用 NOFRAME）
 */
public record OgImageRequest(
        String title,
        String summary,
        String author,
        String date,
        String category,
        String siteName) {

    /** 全空入参，用于兜底渲染。 */
    public static final OgImageRequest EMPTY = new OgImageRequest(null, null, null, null, null, null);
}

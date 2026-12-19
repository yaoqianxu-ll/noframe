package com.noframe.inspiration.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 灵感收集箱记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_inspiration")
public class BlogInspiration extends BaseEntity {

    /** 所属用户 ID */
    private Long userId;

    /** 类型：TEXT 文本 / LINK 链接 / IMAGE 图片 */
    private String type;

    /** 文本内容（≤2000） */
    private String content;

    /** 链接（可空） */
    private String url;

    /** 图片地址（可空） */
    private String imageUrl;

    /** 来源：WEB / SHARE / TELEGRAM */
    private String source;

    /** 状态：0 收件箱 / 1 已整理 / 2 已归档 */
    private Integer status;

    /** AI 生成的写作提纲（Markdown，可空） */
    private String outline;

    /** AI 拟定的文章标题（可空） */
    private String outlineTitle;

    /** 转为文章后的文章 ID（可空） */
    private Long articleId;
}

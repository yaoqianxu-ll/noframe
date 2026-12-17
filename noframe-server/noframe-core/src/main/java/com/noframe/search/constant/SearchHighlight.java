package com.noframe.search.constant;

/**
 * 搜索结果高亮标记。
 *
 * <p>不使用 HTML 标签作为高亮标记，避免热门内容中的原始 HTML 被前端直接渲染。
 * 前端按标记切分后以纯文本 + &lt;mark&gt; 节点展示，既保留高亮效果又杜绝 XSS。</p>
 */
public final class SearchHighlight {

    public static final String PRE_TAG = "[[H]]";

    public static final String POST_TAG = "[[/H]]";

    private SearchHighlight() {
    }
}

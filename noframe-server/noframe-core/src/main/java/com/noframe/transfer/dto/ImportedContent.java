package com.noframe.transfer.dto;

/**
 * 单个 Markdown 文件的导入解析结果（内部传递用 DTO）。
 *
 * @param fileName          压缩包内的文件路径，用于导入结果说明
 * @param title             标题
 * @param slugBase          基础 Slug，落库前会再补齐唯一后缀
 * @param summary           摘要
 * @param content           正文
 * @param skippedAttachments 被替换为文字提示的附件引用数量
 */
public record ImportedContent(String fileName, String title, String slugBase, String summary,
                              String content, int skippedAttachments) {
}

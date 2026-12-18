package com.noframe.og;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 分享图渲染测试：不启动 Spring，直接调用 {@link OgImageService#render(OgImageRequest)}。
 */
class OgImageServiceTest {

    private final OgImageService service = new OgImageService();

    @Test
    void shouldRenderPngWithExpectedSize() throws Exception {
        byte[] bytes = service.render(new OgImageRequest(
                "用 Java2D 动态生成分享图",
                "无封面文章自动使用 1200x630 的分享卡片，标题、摘要、作者、日期与分类一应俱全。",
                "李岳", "2025.01.01", "技术", "NOFRAME"));

        assertNotNull(bytes);
        assertTrue(bytes.length > 1024, "PNG 体积过小，可能渲染失败");
        assertEquals((byte) 0x89, bytes[0], "PNG 魔数第 1 字节");
        assertEquals((byte) 0x50, bytes[1], "PNG 魔数第 2 字节");
        assertEquals((byte) 0x4E, bytes[2], "PNG 魔数第 3 字节");
        assertEquals((byte) 0x47, bytes[3], "PNG 魔数第 4 字节");

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image, "ImageIO 无法解析渲染结果");
        assertEquals(1200, image.getWidth());
        assertEquals(630, image.getHeight());
    }

    @Test
    void shouldHandleLongChineseTitle() throws Exception {
        String longTitle = "这是一个非常非常长的中文标题，用来验证自动换行、行数上限、省略号截断，以及最坏情况下"
                + "标题三行加上摘要两行也不会溢出画布，同时保证不抛出任何异常并且仍然输出合法的 PNG 图片。";
        String longSummary = "摘要同样可能很长，包含很多中文字符与 English words 混排，"
                + "需要在最多两行内完成折行并截断，末尾补省略号，绝不能压到底部的作者与日期信息。";

        byte[] bytes = assertDoesNotThrow(() -> service.render(new OgImageRequest(
                longTitle, longSummary, "一个很长很长的作者昵称用于测试底部裁剪", "2025.12.31",
                "很长很长的分类名用于测试角标裁剪", "NOFRAME 站点")));

        assertEquals((byte) 0x89, bytes[0]);
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image);
        assertEquals(1200, image.getWidth());
        assertEquals(630, image.getHeight());
    }

    @Test
    void shouldRenderWithEmptyAndNullFields() throws Exception {
        byte[] bytes = assertDoesNotThrow(() -> service.render(OgImageRequest.EMPTY));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image);
        assertEquals(1200, image.getWidth());
        assertEquals(630, image.getHeight());

        byte[] titleOnly = assertDoesNotThrow(() -> service.render(
                new OgImageRequest("只有标题", null, null, null, null, null)));
        assertNotNull(ImageIO.read(new ByteArrayInputStream(titleOnly)));
    }
}

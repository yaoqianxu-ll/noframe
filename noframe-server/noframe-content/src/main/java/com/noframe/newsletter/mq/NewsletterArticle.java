package com.noframe.newsletter.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Newsletter 中的文章摘要，随 MQ 消息投递。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NewsletterArticle {

    private Long id;

    private String title;

    private String summary;

    private String slug;

    private String publishTime;
}

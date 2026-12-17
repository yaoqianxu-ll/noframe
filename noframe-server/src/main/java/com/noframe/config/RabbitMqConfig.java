package com.noframe.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.amqp.RabbitTemplateCustomizer;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 队列与消息转换配置。
 */
@Configuration
public class RabbitMqConfig {

    public static final String CHAT_EXCHANGE = "noframe.chat.exchange";
    public static final String CHAT_QUEUE = "noframe.chat.persist.queue";
    public static final String CHAT_ROUTING_KEY = "chat.persist";
    public static final String CHAT_DLQ = "noframe.chat.dead.queue";
    public static final String CHAT_DEAD_ROUTING_KEY = "chat.dead";

    public static final String NOTIFY_EXCHANGE = "noframe.notify.exchange";
    public static final String NOTIFY_QUEUE = "noframe.notify.push.queue";
    public static final String NOTIFY_ROUTING_KEY = "notify.push";
    public static final String NOTIFY_DLQ = "noframe.notify.dead.queue";
    public static final String NOTIFY_DEAD_ROUTING_KEY = "notify.dead";

    public static final String ADMIN_NOTIFY_EXCHANGE = "noframe.admin.notify.exchange";
    public static final String ADMIN_NOTIFY_QUEUE = "noframe.admin.notify.queue";
    public static final String ADMIN_NOTIFY_ROUTING_KEY = "admin.notify.push";
    public static final String ADMIN_NOTIFY_DLQ = "noframe.admin.notify.dead.queue";
    public static final String ADMIN_NOTIFY_DEAD_ROUTING_KEY = "admin.notify.dead";

    public static final String ADMIN_MAIL_QUEUE = "noframe.admin.mail.queue";
    public static final String ADMIN_MAIL_ROUTING_KEY = "admin.notify.mail";
    public static final String ADMIN_MAIL_DLQ = "noframe.admin.mail.dead.queue";
    public static final String ADMIN_MAIL_DEAD_ROUTING_KEY = "admin.mail.dead";

    public static final String USER_MAIL_QUEUE = "noframe.user.mail.queue";
    public static final String USER_MAIL_ROUTING_KEY = "user.notify.mail";
    public static final String USER_MAIL_DLQ = "noframe.user.mail.dead.queue";
    public static final String USER_MAIL_DEAD_ROUTING_KEY = "user.mail.dead";

    public static final String ARTICLE_EXCHANGE = "noframe.article.exchange";
    public static final String ARTICLE_QUEUE = "noframe.article.push.queue";
    public static final String ARTICLE_ROUTING_KEY = "article.push";
    public static final String ARTICLE_DLQ = "noframe.article.dead.queue";
    public static final String ARTICLE_DEAD_ROUTING_KEY = "article.dead";

    public static final String DLX_EXCHANGE = "noframe.dlx.exchange";

    public static final String NEWSLETTER_EXCHANGE = "noframe.newsletter.exchange";
    public static final String NEWSLETTER_QUEUE = "noframe.newsletter.send.queue";
    public static final String NEWSLETTER_ROUTING_KEY = "newsletter.send";
    public static final String NEWSLETTER_DLQ = "noframe.newsletter.dead.queue";
    public static final String NEWSLETTER_DEAD_ROUTING_KEY = "newsletter.dead";

    @Bean
    public DirectExchange chatExchange() {
        return new DirectExchange(CHAT_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue chatDeadQueue() {
        return QueueBuilder.durable(CHAT_DLQ).build();
    }

    @Bean
    public Binding chatDeadBinding(Queue chatDeadQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(chatDeadQueue).to(deadLetterExchange).with(CHAT_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue chatPersistQueue() {
        return QueueBuilder.durable(CHAT_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(CHAT_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding chatPersistBinding(@Qualifier("chatPersistQueue") Queue queue,
                                      @Qualifier("chatExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(CHAT_ROUTING_KEY);
    }

    @Bean
    public DirectExchange notifyExchange() {
        return new DirectExchange(NOTIFY_EXCHANGE, true, false);
    }

    @Bean
    public Queue notifyDeadQueue() {
        return QueueBuilder.durable(NOTIFY_DLQ).build();
    }

    @Bean
    public Binding notifyDeadBinding(Queue notifyDeadQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(notifyDeadQueue).to(deadLetterExchange).with(NOTIFY_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue notifyPushQueue() {
        return QueueBuilder.durable(NOTIFY_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(NOTIFY_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding notifyPushBinding(@Qualifier("notifyPushQueue") Queue queue,
                                     @Qualifier("notifyExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(NOTIFY_ROUTING_KEY);
    }

    @Bean
    public DirectExchange adminNotifyExchange() {
        return new DirectExchange(ADMIN_NOTIFY_EXCHANGE, true, false);
    }

    @Bean
    public Queue adminNotifyDeadQueue() {
        return QueueBuilder.durable(ADMIN_NOTIFY_DLQ).build();
    }

    @Bean
    public Binding adminNotifyDeadBinding(@Qualifier("adminNotifyDeadQueue") Queue queue,
                                          DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(queue).to(deadLetterExchange).with(ADMIN_NOTIFY_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue adminNotifyPushQueue() {
        return QueueBuilder.durable(ADMIN_NOTIFY_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(ADMIN_NOTIFY_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding adminNotifyPushBinding(@Qualifier("adminNotifyPushQueue") Queue queue,
                                          @Qualifier("adminNotifyExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ADMIN_NOTIFY_ROUTING_KEY);
    }

    @Bean
    public Queue adminMailDeadQueue() {
        return QueueBuilder.durable(ADMIN_MAIL_DLQ).build();
    }

    @Bean
    public Binding adminMailDeadBinding(@Qualifier("adminMailDeadQueue") Queue queue,
                                        DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(queue).to(deadLetterExchange).with(ADMIN_MAIL_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue adminMailQueue() {
        return QueueBuilder.durable(ADMIN_MAIL_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(ADMIN_MAIL_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding adminMailBinding(@Qualifier("adminMailQueue") Queue queue,
                                    @Qualifier("adminNotifyExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ADMIN_MAIL_ROUTING_KEY);
    }

    @Bean
    public Queue userMailDeadQueue() {
        return QueueBuilder.durable(USER_MAIL_DLQ).build();
    }

    @Bean
    public Binding userMailDeadBinding(@Qualifier("userMailDeadQueue") Queue queue,
                                       DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(queue).to(deadLetterExchange).with(USER_MAIL_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue userMailQueue() {
        return QueueBuilder.durable(USER_MAIL_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(USER_MAIL_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding userMailBinding(@Qualifier("userMailQueue") Queue queue,
                                   @Qualifier("adminNotifyExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(USER_MAIL_ROUTING_KEY);
    }

    @Bean
    public DirectExchange articleExchange() {
        return new DirectExchange(ARTICLE_EXCHANGE, true, false);
    }

    @Bean
    public Queue articleDeadQueue() {
        return QueueBuilder.durable(ARTICLE_DLQ).build();
    }

    @Bean
    public Binding articleDeadBinding(Queue articleDeadQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(articleDeadQueue).to(deadLetterExchange).with(ARTICLE_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue articlePushQueue() {
        return QueueBuilder.durable(ARTICLE_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(ARTICLE_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding articlePushBinding(@Qualifier("articlePushQueue") Queue queue,
                                      @Qualifier("articleExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ARTICLE_ROUTING_KEY);
    }

    @Bean
    public DirectExchange newsletterExchange() {
        return new DirectExchange(NEWSLETTER_EXCHANGE, true, false);
    }

    @Bean
    public Queue newsletterDeadQueue() {
        return QueueBuilder.durable(NEWSLETTER_DLQ).build();
    }

    @Bean
    public Binding newsletterDeadBinding(Queue newsletterDeadQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(newsletterDeadQueue).to(deadLetterExchange).with(NEWSLETTER_DEAD_ROUTING_KEY);
    }

    @Bean
    public Queue newsletterSendQueue() {
        return QueueBuilder.durable(NEWSLETTER_QUEUE)
                .deadLetterExchange(DLX_EXCHANGE)
                .deadLetterRoutingKey(NEWSLETTER_DEAD_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding newsletterSendBinding(@Qualifier("newsletterSendQueue") Queue queue,
                                         @Qualifier("newsletterExchange") DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(NEWSLETTER_ROUTING_KEY);
    }

    /**
     * 使用 Spring 的 ObjectMapper，LocalDateTime 与接口序列化格式保持一致。
     */
    @Bean
    public MessageConverter rabbitMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    /**
     * 消息默认持久化投递。
     */
    @Bean
    public RabbitTemplateCustomizer persistentRabbitTemplateCustomizer() {
        return template -> template.setBeforePublishPostProcessors(message -> {
            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            return message;
        });
    }
}

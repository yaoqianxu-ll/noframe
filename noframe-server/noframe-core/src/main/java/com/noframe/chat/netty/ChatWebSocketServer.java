package com.noframe.chat.netty;

import com.noframe.config.NoframeProperties;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Netty WebSocket 服务，随 Spring 生命周期启动 / 关闭。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketServer implements SmartLifecycle, DisposableBean {

    private final NoframeProperties properties;
    private final ChatWebSocketHandler chatWebSocketHandler;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    /**
     * 业务线程组：JDBC / Redis / RabbitMQ 调用不在 Netty EventLoop 上执行。
     */
    private EventExecutorGroup businessGroup;
    private Channel serverChannel;
    private volatile boolean running;

    @Override
    public void start() {
        if (!properties.getChat().isEnabled() || running) {
            return;
        }
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();
        businessGroup = new DefaultEventExecutorGroup(4);
        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline()
                                    .addLast(new HttpServerCodec())
                                    .addLast(new HttpObjectAggregator(64 * 1024))
                                    .addLast(new IdleStateHandler(properties.getChat().getHeartbeatSeconds(), 0, 0))
                                    .addLast(new QueryTokenHandler())
                                    .addLast(new WebSocketServerProtocolHandler(properties.getChat().getPath(),
                                            null, true, 64 * 1024, false, true))
                                    .addLast(businessGroup, chatWebSocketHandler);
                        }
                    });
            serverChannel = bootstrap.bind(properties.getChat().getPort()).sync().channel();
            running = true;
            log.info("Netty 聊天服务已启动，端口: {}, 路径: {}",
                    properties.getChat().getPort(), properties.getChat().getPath());
        } catch (Exception e) {
            log.error("Netty 聊天服务启动失败: {}", e.getMessage());
            shutdownGroups();
            throw new IllegalStateException("Netty 聊天服务启动失败，请检查端口 " + properties.getChat().getPort(), e);
        }
    }

    @Override
    public void stop() {
        running = false;
        if (serverChannel != null) {
            serverChannel.close();
            serverChannel = null;
        }
        shutdownGroups();
    }

    private void shutdownGroups() {
        if (bossGroup != null) {
            bossGroup.shutdownGracefully(0, 2, TimeUnit.SECONDS);
            bossGroup = null;
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully(0, 2, TimeUnit.SECONDS);
            workerGroup = null;
        }
        if (businessGroup != null) {
            businessGroup.shutdownGracefully(0, 2, TimeUnit.SECONDS);
            businessGroup = null;
        }
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void destroy() {
        stop();
    }
}

package com.noframe.chat.netty;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.chat.dto.ChatSendPayload;
import com.noframe.chat.mq.ChatEventPublisher;
import com.noframe.chat.mq.ChatMessageEvent;
import com.noframe.chat.service.ChatMessageService;
import com.noframe.chat.service.ChatPresenceService;
import com.noframe.chat.service.ChatReadService;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.common.exception.BusinessException;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.CloseWebSocketFrame;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 聊天 WebSocket 业务处理器。
 */
@Slf4j
@Component
@ChannelHandler.Sharable
@RequiredArgsConstructor
public class ChatWebSocketHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private final NettyChatSessionRegistry registry;
    private final ChatPresenceService presenceService;
    private final ChatEventPublisher eventPublisher;
    private final ChatMessageService messageService;
    private final ChatReadService readService;
    private final SysUserMapper userMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof WebSocketServerProtocolHandler.HandshakeComplete) {
            String token = ctx.channel().attr(QueryTokenHandler.TOKEN).get();
            if (token == null || token.isBlank()) {
                reject(ctx);
                return;
            }
            Long userId;
            try {
                Object loginId = StpUtil.getLoginIdByToken(token);
                userId = loginId == null ? null : Long.valueOf(String.valueOf(loginId));
            } catch (RuntimeException e) {
                userId = null;
            }
            if (userId == null) {
                reject(ctx);
                return;
            }
            SysUser user = userMapper.selectById(userId);
            if (user == null || user.getStatus() == null || user.getStatus() != 1) {
                reject(ctx);
                return;
            }
            registry.bind(userId, ctx.channel());
            presenceService.online(userId);
            send(ctx, "CONNECTED", Map.of("userId", userId));
            return;
        }
        if (evt instanceof IdleStateEvent) {
            ctx.close();
            return;
        }
        super.userEventTriggered(ctx, evt);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        if (!validateSession(ctx)) {
            return;
        }
        try {
            JsonNode root = objectMapper.readTree(frame.text());
            String type = root.path("type").asText("");
            JsonNode data = root.get("data");
            switch (type) {
                case "PING" -> send(ctx, "PONG", null);
                case "CHAT_SEND" -> handleSend(ctx, data);
                case "CHAT_READ" -> handleRead(ctx, data);
                default -> sendError(ctx, "未知消息类型");
            }
        } catch (BusinessException e) {
            sendError(ctx, e.getMessage());
        } catch (Exception e) {
            log.warn("WebSocket 消息处理失败: {}", e.getMessage());
            sendError(ctx, "消息处理失败");
        }
    }

    private void handleSend(ChannelHandlerContext ctx, JsonNode data) throws Exception {
        if (data == null) {
            sendError(ctx, "消息内容不能为空");
            return;
        }
        ChatSendPayload payload = objectMapper.treeToValue(data, ChatSendPayload.class);
        Long userId = channelUserId(ctx);
        if (userId == null || payload.getRoomId() == null) {
            sendError(ctx, "消息参数不完整");
            return;
        }
        if (payload.getClientMsgId() != null && payload.getClientMsgId().length() > 64) {
            sendError(ctx, "客户端消息ID过长");
            return;
        }
        messageService.validateSend(payload.getRoomId(), userId, payload.getMsgType(),
                payload.getContent(), payload.getArticleId(), payload.getExtra());
        String clientMsgId = payload.getClientMsgId();
        if (clientMsgId == null || clientMsgId.isBlank()) {
            clientMsgId = java.util.UUID.randomUUID().toString();
        }
        ChatMessageEvent event = new ChatMessageEvent(payload.getRoomId(), userId, payload.getMsgType(),
                payload.getContent(), payload.getArticleId(), clientMsgId, payload.getExtra());
        eventPublisher.publish(event);
    }

    private void handleRead(ChannelHandlerContext ctx, JsonNode data) {
        Long userId = channelUserId(ctx);
        if (data == null || userId == null || !data.hasNonNull("roomId") || !data.hasNonNull("messageId")) {
            sendError(ctx, "已读参数不完整");
            return;
        }
        Long roomId = data.get("roomId").asLong();
        Long messageId = data.get("messageId").asLong();
        Long cursor = readService.markRead(roomId, messageId, userId);
        readService.broadcast(roomId, userId, cursor);
    }

    private Long channelUserId(ChannelHandlerContext ctx) {
        return registry.userId(ctx.channel());
    }

    /**
     * 长连接期间持续校验 token：登出 / 踢下线 / 无操作超时后立即断开。
     */
    private boolean validateSession(ChannelHandlerContext ctx) {
        String token = ctx.channel().attr(QueryTokenHandler.TOKEN).get();
        if (token == null || token.isBlank()) {
            reject(ctx);
            return false;
        }
        try {
            if (StpUtil.getLoginIdByToken(token) == null) {
                reject(ctx);
                return false;
            }
            long lastActive = StpUtil.getStpLogic().getTokenLastActiveTime(token);
            if (lastActive == -2) {
                // 登录后首次建立 WS：初始化活跃时间，避免被误判为无操作超时
                StpUtil.getStpLogic().updateLastActiveToNow(token);
                return true;
            }
            long activeTimeout = StpUtil.getStpLogic().getTokenActiveTimeoutByToken(token);
            if (activeTimeout == -2) {
                reject(ctx);
                return false;
            }
            if (activeTimeout != -1) {
                StpUtil.getStpLogic().updateLastActiveToNow(token);
            }
            return true;
        } catch (RuntimeException e) {
            reject(ctx);
            return false;
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Long userId = registry.unbind(ctx.channel());
        if (userId != null && !registry.isOnline(userId)) {
            presenceService.offline(userId);
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("WebSocket 连接异常: {}", cause.getMessage());
        ctx.close();
    }

    private void send(ChannelHandlerContext ctx, String type, Object data) {
        try {
            ctx.writeAndFlush(new TextWebSocketFrame(
                    objectMapper.writeValueAsString(new WsEnvelope(type, data))));
        } catch (Exception e) {
            log.warn("WebSocket 响应序列化失败: {}", e.getMessage());
        }
    }

    private void reject(ChannelHandlerContext ctx) {
        ctx.writeAndFlush(new CloseWebSocketFrame(1008, "unauthorized"))
                .addListener(ChannelFutureListener.CLOSE);
    }

    private void sendError(ChannelHandlerContext ctx, String message) {
        send(ctx, "ERROR", Map.of("message", message == null ? "操作失败" : message));
    }
}

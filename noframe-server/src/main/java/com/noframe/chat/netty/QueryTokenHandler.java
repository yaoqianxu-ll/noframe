package com.noframe.chat.netty;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.QueryStringDecoder;
import io.netty.util.AttributeKey;

import java.util.List;

/**
 * 握手前从 query 提取 Sa-Token。
 */
public class QueryTokenHandler extends ChannelInboundHandlerAdapter {

    public static final AttributeKey<String> TOKEN = AttributeKey.valueOf("noframe.chat.token");

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof FullHttpRequest request) {
            QueryStringDecoder decoder = new QueryStringDecoder(request.uri());
            List<String> tokens = decoder.parameters().get("token");
            if (tokens != null && !tokens.isEmpty()) {
                String token = tokens.get(0);
                if (token.startsWith("Bearer ")) {
                    token = token.substring(7);
                }
                ctx.channel().attr(TOKEN).set(token);
            }
        }
        ctx.fireChannelRead(msg);
    }
}

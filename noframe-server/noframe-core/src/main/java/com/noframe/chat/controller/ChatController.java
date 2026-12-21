package com.noframe.chat.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.article.entity.BlogArticle;
import com.noframe.chat.dto.ArticleShareRequest;
import com.noframe.chat.dto.CardShareRequest;
import com.noframe.chat.dto.ChatInviteRequest;
import com.noframe.chat.dto.ChatMessageRequest;
import com.noframe.chat.dto.ChatPrivateRequest;
import com.noframe.chat.dto.ChatReadRequest;
import com.noframe.chat.dto.ChatRoomCreateRequest;
import com.noframe.chat.service.ChatMessageService;
import com.noframe.chat.service.ChatPresenceService;
import com.noframe.chat.service.ChatPushService;
import com.noframe.chat.service.ChatReadService;
import com.noframe.chat.service.ChatRoomService;
import com.noframe.chat.vo.ChatMemberVO;
import com.noframe.chat.vo.ChatMessageVO;
import com.noframe.chat.vo.ChatRoomVO;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.Result;
import com.noframe.friend.service.FriendService;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 聊天接口（REST 作为 WebSocket 的降级与测试入口）。
 */
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "聊天")
public class ChatController {

    private final ChatRoomService roomService;
    private final ChatMessageService messageService;
    private final ChatReadService readService;
    private final ChatPushService pushService;
    private final ChatPresenceService presenceService;
    private final FriendService friendService;
    private final NotificationService notificationService;

    @GetMapping("/rooms")
    @Operation(summary = "我的聊天室列表")
    public Result<List<ChatRoomVO>> rooms() {
        return Result.ok(roomService.listRooms(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/rooms")
    @Operation(summary = "创建群聊（至少3人）")
    public Result<ChatRoomVO> createRoom(@Valid @RequestBody ChatRoomCreateRequest request) {
        return Result.ok(roomService.createGroup(request, StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/rooms/{id}")
    @Operation(summary = "聊天室详情")
    public Result<ChatRoomVO> roomDetail(@PathVariable Long id) {
        return Result.ok(roomService.detail(id, StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/rooms/{id}/messages")
    @Operation(summary = "历史消息（返回正序）")
    public Result<List<ChatMessageVO>> messages(
            @PathVariable Long id,
            @RequestParam(required = false) Long beforeId,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int pageSize) {
        return Result.ok(messageService.page(id, beforeId, pageSize, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/rooms/{id}/messages")
    @Operation(summary = "发送消息")
    public Result<ChatMessageVO> send(@PathVariable Long id, @Valid @RequestBody ChatMessageRequest request) {
        ChatMessageVO message = messageService.send(id, StpUtil.getLoginIdAsLong(), request.getMsgType(),
                request.getContent(), request.getArticleId(), request.getClientMsgId(), request.getExtra());
        pushService.pushToRoom(id, new WsEnvelope("CHAT_MESSAGE", message));
        return Result.ok(message);
    }

    @PostMapping("/rooms/{id}/read")
    @Operation(summary = "更新已读游标")
    public Result<Long> read(@PathVariable Long id, @Valid @RequestBody ChatReadRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        Long cursor = readService.markRead(id, request.getMessageId(), userId);
        readService.broadcast(id, userId, cursor);
        return Result.ok(cursor);
    }

    @GetMapping("/rooms/{id}/messages/{messageId}/readers")
    @Operation(summary = "查看已读成员")
    public Result<List<ChatMemberVO>> readers(@PathVariable Long id, @PathVariable Long messageId) {
        return Result.ok(messageService.readers(id, messageId, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/rooms/{id}/invite")
    @Operation(summary = "邀请好友加入聊天室")
    public Result<Void> invite(@PathVariable Long id, @Valid @RequestBody ChatInviteRequest request) {
        roomService.invite(id, request.getUserIds(), StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @PostMapping("/invites/{notificationId}/accept")
    @Operation(summary = "接受聊天室邀请")
    public Result<ChatRoomVO> acceptInvite(@PathVariable Long notificationId) {
        return Result.ok(roomService.acceptInvite(notificationId, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/invites/{notificationId}/reject")
    @Operation(summary = "拒绝聊天室邀请")
    public Result<Void> rejectInvite(@PathVariable Long notificationId) {
        roomService.rejectInvite(notificationId, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @PostMapping("/private")
    @Operation(summary = "打开私聊")
    public Result<ChatRoomVO> privateChat(@Valid @RequestBody ChatPrivateRequest request) {
        return Result.ok(roomService.createPrivate(StpUtil.getLoginIdAsLong(), request.getUserId()));
    }

    @PostMapping("/share-article")
    @Operation(summary = "分享文章到聊天室 / 私聊")
    public Result<ChatMessageVO> shareArticle(@Valid @RequestBody ArticleShareRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        BlogArticle article = messageService.requirePublicArticle(request.getArticleId());
        if (request.getRoomId() != null) {
            ChatMessageVO message = messageService.shareArticle(request.getArticleId(), request.getRoomId(), userId);
            pushService.pushToRoom(request.getRoomId(), new WsEnvelope("CHAT_MESSAGE", message));
            return Result.ok(message);
        }
        if (request.getUserId() == null) {
            throw new BusinessException("请选择聊天室或好友");
        }
        if (request.getUserId().equals(userId)) {
            throw new BusinessException("不能分享给自己");
        }
        if (!friendService.areFriends(userId, request.getUserId())) {
            throw new BusinessException("只能分享给好友");
        }
        ChatRoomVO room = roomService.createPrivate(userId, request.getUserId());
        ChatMessageVO message = messageService.shareArticle(request.getArticleId(), room.getId(), userId);
        pushService.pushToRoom(room.getId(), new WsEnvelope("CHAT_MESSAGE", message));
        // 分享给作者本人时，作者已收到“文章被分享”通知，避免重复
        if (!request.getUserId().equals(article.getAuthorId())) {
            notificationService.create(request.getUserId(), "ARTICLE_SHARE", "文章分享",
                    "好友向你分享了文章《" + article.getTitle() + "》",
                    "ARTICLE", article.getId(), "/journal/" + article.getSlug());
        }
        return Result.ok(message);
    }

    @PostMapping("/share-card")
    @Operation(summary = "分享个人名片到聊天室 / 私聊")
    public Result<ChatMessageVO> shareCard(@Valid @RequestBody CardShareRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        SysUser cardUser = messageService.requireCardUser(request.getCardUserId());
        String cardName = StringUtils.hasText(cardUser.getNickname())
                ? cardUser.getNickname()
                : (StringUtils.hasText(cardUser.getUsername()) ? cardUser.getUsername() : "用户");
        if (request.getRoomId() != null) {
            ChatMessageVO message = messageService.shareCard(request.getCardUserId(), request.getRoomId(), userId);
            pushService.pushToRoom(request.getRoomId(), new WsEnvelope("CHAT_MESSAGE", message));
            return Result.ok(message);
        }
        if (request.getUserId() == null) {
            throw new BusinessException("请选择聊天室或好友");
        }
        if (request.getUserId().equals(userId)) {
            throw new BusinessException("不能分享给自己");
        }
        if (!friendService.areFriends(userId, request.getUserId())) {
            throw new BusinessException("只能分享给好友");
        }
        ChatRoomVO room = roomService.createPrivate(userId, request.getUserId());
        ChatMessageVO message = messageService.shareCard(request.getCardUserId(), room.getId(), userId);
        pushService.pushToRoom(room.getId(), new WsEnvelope("CHAT_MESSAGE", message));
        notificationService.create(request.getUserId(), "PROFILE_CARD_SHARE", "名片分享",
                "好友向你分享了「" + cardName + "」的个人名片",
                "USER", request.getCardUserId(), "/card/" + request.getCardUserId());
        return Result.ok(message);
    }

    @GetMapping("/online")
    @Operation(summary = "批量查询在线状态")
    public Result<List<Long>> online(@RequestParam String userIds) {
        List<Long> ids = new ArrayList<>();
        for (String part : userIds.split(",")) {
            if (part.isBlank()) {
                continue;
            }
            try {
                ids.add(Long.valueOf(part.trim()));
            } catch (NumberFormatException ignored) {
                // 忽略非法 ID
            }
        }
        List<Long> result = new ArrayList<>();
        for (Long id : ids) {
            if (presenceService.isOnline(id)) {
                result.add(id);
            }
        }
        return Result.ok(result);
    }
}

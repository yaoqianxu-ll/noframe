package com.noframe.chat.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.chat.entity.ChatMessage;
import com.noframe.chat.entity.ChatRoom;
import com.noframe.chat.entity.ChatRoomMember;
import com.noframe.chat.mapper.ChatMessageMapper;
import com.noframe.chat.mapper.ChatRoomMapper;
import com.noframe.chat.mapper.ChatRoomMemberMapper;
import com.noframe.chat.vo.ChatMemberVO;
import com.noframe.chat.vo.ChatMessageVO;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 聊天消息服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMessageService {

    private static final int PREVIEW_MAX = 255;
    private static final Pattern SAFE_IMAGE_URL = Pattern.compile("^(https?://|/uploads/).+", Pattern.CASE_INSENSITIVE);

    private final ChatMessageMapper messageMapper;
    private final ChatRoomMapper roomMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final BlogArticleMapper articleMapper;
    private final BlogArticleCollaboratorMapper collaboratorMapper;
    private final SysUserMapper userMapper;
    private final StringRedisTemplate redisTemplate;
    private final ChatPresenceService presenceService;
    private final NotificationService notificationService;

    @Transactional
    public ChatMessageVO send(Long roomId, Long userId, String msgType, String content,
                              Long articleId, String clientMsgId) {
        ChatRoom room = requireRoom(roomId);
        ChatRoomMember member = requireMember(roomId, userId);
        validateMessage(msgType, content, articleId);
        if (StringUtils.hasText(clientMsgId) && clientMsgId.length() > 64) {
            throw new BusinessException("客户端消息ID过长");
        }
        if (StringUtils.hasText(clientMsgId)) {
            ChatMessage existing = messageMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ChatMessage>()
                    .eq(ChatMessage::getClientMsgId, clientMsgId)
                    .eq(ChatMessage::getSenderId, userId)
                    .eq(ChatMessage::getRoomId, roomId)
                    .last("LIMIT 1"));
            if (existing != null) {
                return toVO(existing);
            }
        }
        return persist(room, member, msgType, content, articleId, clientMsgId);
    }

    @Transactional
    public ChatMessageVO sendSystem(Long roomId, Long senderId, String content) {
        ChatRoom room = requireRoom(roomId);
        ChatRoomMember member = requireMember(roomId, senderId);
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("系统消息内容不能为空");
        }
        return persist(room, member, "SYSTEM", content, null, null);
    }

    public void validateSend(Long roomId, Long userId, String msgType, String content, Long articleId) {
        requireRoom(roomId);
        requireMember(roomId, userId);
        validateMessage(msgType, content, articleId);
        if ("ARTICLE".equals(msgType)) {
            requirePublicArticle(articleId);
        }
    }

    public List<ChatMessageVO> page(Long roomId, Long beforeId, int pageSize, Long userId) {
        requireMember(roomId, userId);
        int limit = Math.max(1, Math.min(pageSize, 100));
        List<ChatMessage> messages = messageMapper.selectBefore(roomId, beforeId, limit);
        if (messages.isEmpty()) {
            return List.of();
        }
        Collections.reverse(messages);
        java.util.Set<Long> senderIds = messages.stream().map(ChatMessage::getSenderId)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        java.util.Set<Long> articleIds = messages.stream().map(ChatMessage::getArticleId)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        java.util.Map<Long, SysUser> users = new java.util.HashMap<>();
        if (!senderIds.isEmpty()) {
            userMapper.selectBatchIds(senderIds).forEach(user -> users.put(user.getId(), user));
        }
        java.util.Map<Long, BlogArticle> articles = new java.util.HashMap<>();
        if (!articleIds.isEmpty()) {
            articleMapper.selectBatchIds(articleIds).forEach(article -> articles.put(article.getId(), article));
        }
        return messages.stream().map(message -> toVO(message, users, articles)).toList();
    }

    public ChatMessageVO shareArticle(Long articleId, Long roomId, Long userId) {
        BlogArticle article = requirePublicArticle(articleId);
        ChatMessageVO message = send(roomId, userId, "ARTICLE", article.getTitle(), article.getId(), null);
        SysUser actor = userMapper.selectById(userId);
        String nickname = actor == null || !StringUtils.hasText(actor.getNickname())
                ? "有人" : actor.getNickname();
        Set<Long> recipients = new LinkedHashSet<>();
        if (article.getAuthorId() != null) {
            recipients.add(article.getAuthorId());
        }
        recipients.addAll(collaboratorMapper.selectUserIdsByArticleId(article.getId()));
        recipients.remove(null);
        recipients.remove(userId);
        if (!recipients.isEmpty()) {
            // 作者与共创者都会收到分享通知
            notificationService.createBatch(recipients, "ARTICLE_SHARE", "文章被分享",
                    nickname + " 在聊天中分享了文章《" + article.getTitle() + "》",
                    "ARTICLE", article.getId(), "/journal/" + article.getSlug());
        }
        return message;
    }

    public List<ChatMemberVO> readers(Long roomId, Long messageId, Long userId) {
        requireMember(roomId, userId);
        ChatMessage message = messageMapper.selectById(messageId);
        if (message == null || !message.getRoomId().equals(roomId)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "消息不存在");
        }
        List<ChatRoomMember> members = memberMapper.selectActiveMembers(roomId);
        if (members.isEmpty()) {
            return List.of();
        }
        Set<Long> online = presenceService.onlineUserIds();
        List<Long> userIds = members.stream().map(ChatRoomMember::getUserId).toList();
        var userMap = new java.util.HashMap<Long, SysUser>();
        userMapper.selectBatchIds(userIds).forEach(user -> userMap.put(user.getId(), user));
        List<ChatMemberVO> result = new ArrayList<>();
        for (ChatRoomMember member : members) {
            if (member.getUserId().equals(message.getSenderId())) {
                continue;
            }
            if (member.getLastReadMessageId() == null || member.getLastReadMessageId() < messageId) {
                continue;
            }
            ChatMemberVO vo = toMemberVO(member, userMap.get(member.getUserId()), online);
            vo.setReadTime(member.getUpdateTime());
            result.add(vo);
        }
        return result;
    }

    public boolean isMember(Long roomId, Long userId) {
        return memberMapper.selectActiveMember(roomId, userId) != null;
    }

    private ChatMessageVO persist(ChatRoom room, ChatRoomMember member, String msgType, String content,
                                  Long articleId, String clientMsgId) {
        BlogArticle article = "ARTICLE".equals(msgType) ? requirePublicArticle(articleId) : null;
        ChatMessage message = new ChatMessage();
        message.setRoomId(room.getId());
        message.setSenderId(member.getUserId());
        message.setMsgType(msgType);
        message.setContent(content == null ? "" : ("IMAGE".equals(msgType) ? content.trim() : content));
        message.setArticleId(articleId);
        message.setClientMsgId(StringUtils.hasText(clientMsgId) ? clientMsgId : null);
        message.setExtra("");
        messageMapper.insert(message);

        String preview = buildPreview(msgType, message.getContent(), article);
        roomMapper.update(null, new LambdaUpdateWrapper<ChatRoom>()
                .eq(ChatRoom::getId, room.getId())
                .set(ChatRoom::getLastMessageId, message.getId())
                .set(ChatRoom::getLastMessagePreview, preview)
                .set(ChatRoom::getLastMessageTime, message.getCreateTime() == null
                        ? LocalDateTime.now() : message.getCreateTime()));

        increaseUnread(room.getId(), member.getUserId());
        return toVO(message);
    }

    private void increaseUnread(Long roomId, Long senderId) {
        List<ChatRoomMember> members = memberMapper.selectActiveMembers(roomId);
        for (ChatRoomMember member : members) {
            if (member.getUserId().equals(senderId)) {
                continue;
            }
            String key = RedisKeys.chatUnread(member.getUserId(), roomId);
            try {
                if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                    redisTemplate.opsForValue().increment(key);
                } else {
                    long count = messageMapper.countUnread(roomId, member.getUserId(),
                            member.getLastReadMessageId() == null ? 0L : member.getLastReadMessageId());
                    redisTemplate.opsForValue().set(key, String.valueOf(count));
                }
            } catch (RuntimeException e) {
                log.warn("更新聊天未读数失败: userId={}, error={}", member.getUserId(), e.getMessage());
            }
        }
    }

    private String buildPreview(String msgType, String content, BlogArticle article) {
        if ("IMAGE".equals(msgType)) {
            return "[图片]";
        }
        if ("ARTICLE".equals(msgType)) {
            String title = article != null ? article.getTitle() : content;
            return truncate("[文章] " + (title == null ? "" : title));
        }
        return truncate(content == null ? "" : content);
    }

    private void validateMessage(String msgType, String content, Long articleId) {
        if (msgType == null || !Set.of("TEXT", "IMAGE", "ARTICLE").contains(msgType)) {
            throw new BusinessException("消息类型不正确");
        }
        if ("TEXT".equals(msgType)) {
            if (!StringUtils.hasText(content) || content.length() > 2000) {
                throw new BusinessException("文本消息长度需为1-2000个字符");
            }
        } else if ("IMAGE".equals(msgType)) {
            String url = content == null ? "" : content.trim();
            if (url.isEmpty() || url.length() > 1000 || !SAFE_IMAGE_URL.matcher(url).matches()) {
                throw new BusinessException("图片消息地址不合法");
            }
        } else if (articleId == null) {
            throw new BusinessException("分享文章不能为空");
        }
    }

    public BlogArticle requirePublicArticle(Long articleId) {
        if (articleId == null) {
            throw new BusinessException("文章ID不能为空");
        }
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null || article.getStatus() == null || article.getStatus() != 1
                || article.getReviewStatus() == null || article.getReviewStatus() != 2) {
            throw new BusinessException("文章不存在或未公开");
        }
        return article;
    }

    private ChatRoom requireRoom(Long roomId) {
        ChatRoom room = roomMapper.selectById(roomId);
        if (room == null || room.getStatus() == null || room.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "聊天室不存在");
        }
        return room;
    }

    private ChatRoomMember requireMember(Long roomId, Long userId) {
        ChatRoomMember member = memberMapper.selectActiveMember(roomId, userId);
        if (member == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "你不是该聊天室成员");
        }
        return member;
    }

    private ChatMessageVO toVO(ChatMessage message) {
        return toVO(message, null, null);
    }

    private ChatMessageVO toVO(ChatMessage message, java.util.Map<Long, SysUser> users,
                               java.util.Map<Long, BlogArticle> articles) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(message.getId());
        vo.setRoomId(message.getRoomId());
        vo.setSenderId(message.getSenderId());
        vo.setMsgType(message.getMsgType());
        vo.setContent(message.getContent());
        vo.setArticleId(message.getArticleId());
        vo.setClientMsgId(message.getClientMsgId());
        vo.setExtra(message.getExtra());
        vo.setCreateTime(message.getCreateTime());
        SysUser sender = users != null ? users.get(message.getSenderId())
                : userMapper.selectById(message.getSenderId());
        if (sender != null) {
            vo.setSenderNickname(sender.getNickname());
            vo.setSenderAvatar(sender.getAvatar());
        }
        if (message.getArticleId() != null) {
            BlogArticle article = articles != null ? articles.get(message.getArticleId())
                    : articleMapper.selectById(message.getArticleId());
            if (article != null) {
                vo.setArticleTitle(article.getTitle());
                vo.setArticleSummary(article.getSummary());
                vo.setArticleCover(article.getCover());
                vo.setArticleSlug(article.getSlug());
            }
        }
        return vo;
    }

    private ChatMemberVO toMemberVO(ChatRoomMember member, SysUser user, Set<Long> online) {
        ChatMemberVO vo = new ChatMemberVO();
        vo.setUserId(member.getUserId());
        vo.setRole(member.getRole());
        vo.setLastReadMessageId(member.getLastReadMessageId());
        vo.setJoinTime(member.getJoinTime());
        boolean isOnline = online.contains(member.getUserId());
        vo.setOnline(isOnline);
        if (!isOnline) {
            LocalDateTime lastOnline = presenceService.lastOnlineTime(member.getUserId());
            vo.setLastOnlineTime(lastOnline != null ? lastOnline
                    : (user == null ? null : user.getLastLoginTime()));
        }
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }

    private String truncate(String value) {
        return value.length() > PREVIEW_MAX ? value.substring(0, PREVIEW_MAX) : value;
    }
}

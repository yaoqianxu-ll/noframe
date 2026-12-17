package com.noframe.friend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.chat.service.ChatPresenceService;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.friend.entity.SysUserFriend;
import com.noframe.friend.mapper.SysUserFriendMapper;
import com.noframe.friend.vo.FriendRequestVO;
import com.noframe.friend.vo.FriendVO;
import com.noframe.friend.vo.UserSearchVO;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 好友关系服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FriendService {

    private final SysUserFriendMapper friendMapper;
    private final SysUserMapper userMapper;
    private final ChatPresenceService chatPresenceService;
    private final StringRedisTemplate redisTemplate;

    public List<UserSearchVO> search(String keyword, Long userId) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        String value = keyword.trim();
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStatus, 1)
                .ne(SysUser::getId, userId)
                .and(w -> w.like(SysUser::getUsername, value)
                        .or().like(SysUser::getEmail, value)
                        .or().like(SysUser::getNickname, value))
                .last("LIMIT 20"));
        if (users.isEmpty()) {
            return List.of();
        }
        List<Long> ids = users.stream().map(SysUser::getId).toList();
        List<SysUserFriend> relations = friendMapper.selectList(new LambdaQueryWrapper<SysUserFriend>()
                .and(w -> w.and(x -> x.eq(SysUserFriend::getUserId, userId).in(SysUserFriend::getFriendId, ids))
                        .or(y -> y.in(SysUserFriend::getUserId, ids).eq(SysUserFriend::getFriendId, userId))));
        Map<Long, SysUserFriend> forward = new HashMap<>();
        Map<Long, SysUserFriend> reverse = new HashMap<>();
        for (SysUserFriend relation : relations) {
            if (Objects.equals(relation.getUserId(), userId)) {
                forward.put(relation.getFriendId(), relation);
            } else {
                reverse.put(relation.getUserId(), relation);
            }
        }
        List<UserSearchVO> result = new ArrayList<>(users.size());
        for (SysUser user : users) {
            UserSearchVO vo = new UserSearchVO();
            vo.setUserId(user.getId());
            vo.setNickname(user.getNickname());
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
            vo.setRelationStatus(relationStatus(forward.get(user.getId()), reverse.get(user.getId())));
            result.add(vo);
        }
        return result;
    }

    @Transactional
    public FriendRequestVO sendRequest(String keyword, Long userId) {
        SysUser target = findUser(keyword);
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (Objects.equals(target.getId(), userId)) {
            throw new BusinessException("不能添加自己为好友");
        }
        if (target.getStatus() == null || target.getStatus() != 1) {
            throw new BusinessException("该用户已被禁用");
        }
        SysUserFriend forward = friendMapper.selectOne(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getUserId, userId)
                .eq(SysUserFriend::getFriendId, target.getId())
                .last("LIMIT 1"));
        if (forward != null && forward.getStatus() != null) {
            if (forward.getStatus() == 1) {
                throw new BusinessException("你们已经是好友");
            }
            if (forward.getStatus() == 0) {
                throw new BusinessException("好友请求已发送，请等待对方处理");
            }
        }
        checkRateLimit(userId);

        SysUserFriend reverse = friendMapper.selectOne(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getUserId, target.getId())
                .eq(SysUserFriend::getFriendId, userId)
                .last("LIMIT 1"));
        if (reverse != null && reverse.getStatus() != null && reverse.getStatus() == 0) {
            acceptPair(reverse, target.getId(), userId);
            return toRequestVO(reverse, target, "OUT", 1);
        }
        if (reverse != null && reverse.getStatus() != null && reverse.getStatus() == 1) {
            throw new BusinessException("你们已经是好友");
        }

        if (forward != null) {
            friendMapper.update(null, new LambdaUpdateWrapper<SysUserFriend>()
                    .eq(SysUserFriend::getId, forward.getId())
                    .set(SysUserFriend::getStatus, 0)
                    .set(SysUserFriend::getRemark, ""));
            forward.setStatus(0);
            return toRequestVO(forward, target, "OUT", 0);
        }
        SysUserFriend request = new SysUserFriend();
        request.setUserId(userId);
        request.setFriendId(target.getId());
        request.setStatus(0);
        request.setRemark("");
        friendMapper.insert(request);
        return toRequestVO(request, target, "OUT", 0);
    }

    @Transactional
    public void accept(Long requestId, Long userId) {
        SysUserFriend request = getRequest(requestId);
        if (!Objects.equals(request.getFriendId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权处理该好友请求");
        }
        if (request.getStatus() != null && request.getStatus() == 1) {
            return;
        }
        if (request.getStatus() != null && request.getStatus() == 2) {
            throw new BusinessException("该好友请求已被拒绝");
        }
        acceptPair(request, request.getUserId(), request.getFriendId());
    }

    @Transactional
    public void reject(Long requestId, Long userId) {
        SysUserFriend request = getRequest(requestId);
        if (!Objects.equals(request.getFriendId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权处理该好友请求");
        }
        if (request.getStatus() != null && request.getStatus() != 0) {
            return;
        }
        friendMapper.update(null, new LambdaUpdateWrapper<SysUserFriend>()
                .eq(SysUserFriend::getId, requestId)
                .set(SysUserFriend::getStatus, 2));
    }

    public List<FriendVO> listFriends(Long userId) {
        List<SysUserFriend> relations = friendMapper.selectList(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getUserId, userId)
                .eq(SysUserFriend::getStatus, 1)
                .orderByDesc(SysUserFriend::getUpdateTime));
        if (relations.isEmpty()) {
            return List.of();
        }
        Set<Long> online = chatPresenceService.onlineUserIds();
        List<Long> ids = relations.stream().map(SysUserFriend::getFriendId).toList();
        Map<Long, SysUser> users = new HashMap<>();
        userMapper.selectBatchIds(ids).forEach(user -> users.put(user.getId(), user));
        List<FriendVO> result = new ArrayList<>(relations.size());
        for (SysUserFriend relation : relations) {
            SysUser user = users.get(relation.getFriendId());
            if (user == null) {
                continue;
            }
            FriendVO vo = new FriendVO();
            vo.setUserId(user.getId());
            vo.setNickname(user.getNickname());
            vo.setUsername(user.getUsername());
            vo.setAvatar(user.getAvatar());
            vo.setBio(user.getBio());
            boolean isOnline = online.contains(user.getId());
            vo.setOnline(isOnline);
            if (!isOnline) {
                java.time.LocalDateTime lastOnline = chatPresenceService.lastOnlineTime(user.getId());
                vo.setLastOnlineTime(lastOnline != null ? lastOnline : user.getLastLoginTime());
            }
            vo.setCreateTime(relation.getCreateTime());
            result.add(vo);
        }
        return result;
    }

    public List<FriendRequestVO> listRequests(Long userId) {
        List<SysUserFriend> received = friendMapper.selectList(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getFriendId, userId)
                .eq(SysUserFriend::getStatus, 0)
                .orderByDesc(SysUserFriend::getId));
        List<SysUserFriend> sent = friendMapper.selectList(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getUserId, userId)
                .eq(SysUserFriend::getStatus, 0)
                .orderByDesc(SysUserFriend::getId));
        List<FriendRequestVO> result = new ArrayList<>(received.size() + sent.size());
        for (SysUserFriend relation : received) {
            SysUser other = userMapper.selectById(relation.getUserId());
            if (other != null) {
                result.add(toRequestVO(relation, other, "IN", relation.getStatus()));
            }
        }
        for (SysUserFriend relation : sent) {
            SysUser other = userMapper.selectById(relation.getFriendId());
            if (other != null) {
                result.add(toRequestVO(relation, other, "OUT", relation.getStatus()));
            }
        }
        return result;
    }

    @Transactional
    public void deleteFriend(Long userId, Long friendId) {
        friendMapper.delete(new LambdaQueryWrapper<SysUserFriend>()
                .and(w -> w.and(x -> x.eq(SysUserFriend::getUserId, userId)
                                .eq(SysUserFriend::getFriendId, friendId))
                        .or(y -> y.eq(SysUserFriend::getUserId, friendId)
                                .eq(SysUserFriend::getFriendId, userId))));
    }

    public boolean areFriends(Long userId, Long friendId) {
        if (userId == null || friendId == null || Objects.equals(userId, friendId)) {
            return false;
        }
        return friendMapper.exists(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getUserId, userId)
                .eq(SysUserFriend::getFriendId, friendId)
                .eq(SysUserFriend::getStatus, 1));
    }

    private void acceptPair(SysUserFriend request, Long requesterId, Long accepterId) {
        friendMapper.update(null, new LambdaUpdateWrapper<SysUserFriend>()
                .eq(SysUserFriend::getId, request.getId())
                .set(SysUserFriend::getStatus, 1));
        SysUserFriend reverse = friendMapper.selectOne(new LambdaQueryWrapper<SysUserFriend>()
                .eq(SysUserFriend::getUserId, accepterId)
                .eq(SysUserFriend::getFriendId, requesterId)
                .last("LIMIT 1"));
        if (reverse == null) {
            SysUserFriend relation = new SysUserFriend();
            relation.setUserId(accepterId);
            relation.setFriendId(requesterId);
            relation.setStatus(1);
            relation.setRemark("");
            friendMapper.insert(relation);
        } else if (reverse.getStatus() == null || reverse.getStatus() != 1) {
            friendMapper.update(null, new LambdaUpdateWrapper<SysUserFriend>()
                    .eq(SysUserFriend::getId, reverse.getId())
                    .set(SysUserFriend::getStatus, 1));
        }
    }

    private void checkRateLimit(Long userId) {
        try {
            Boolean first = redisTemplate.opsForValue().setIfAbsent(
                    RedisKeys.friendRate(userId), "1", Duration.ofSeconds(60));
            if (Boolean.FALSE.equals(first)) {
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "好友请求过于频繁，请稍后再试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("好友请求频率限制不可用: {}", e.getMessage());
        }
    }

    private SysUser findUser(String keyword) {
        String value = keyword == null ? "" : keyword.trim();
        if (value.isEmpty()) {
            return null;
        }
        return userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .and(w -> w.eq(SysUser::getUsername, value).or().eq(SysUser::getEmail, value))
                .last("LIMIT 1"));
    }

    private SysUserFriend getRequest(Long requestId) {
        SysUserFriend request = friendMapper.selectById(requestId);
        if (request == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "好友请求不存在");
        }
        return request;
    }

    private String relationStatus(SysUserFriend forward, SysUserFriend reverse) {
        if (forward != null && forward.getStatus() != null && forward.getStatus() == 1) {
            return "FRIEND";
        }
        if (reverse != null && reverse.getStatus() != null && reverse.getStatus() == 1) {
            return "FRIEND";
        }
        if (forward != null && forward.getStatus() != null && forward.getStatus() == 0) {
            return "PENDING_OUT";
        }
        if (reverse != null && reverse.getStatus() != null && reverse.getStatus() == 0) {
            return "PENDING_IN";
        }
        return "NONE";
    }

    private FriendRequestVO toRequestVO(SysUserFriend relation, SysUser other, String direction, Integer status) {
        FriendRequestVO vo = new FriendRequestVO();
        vo.setId(relation.getId());
        vo.setUserId(other.getId());
        vo.setNickname(other.getNickname());
        vo.setUsername(other.getUsername());
        vo.setAvatar(other.getAvatar());
        vo.setDirection(direction);
        vo.setStatus(status);
        vo.setCreateTime(relation.getCreateTime());
        return vo;
    }
}

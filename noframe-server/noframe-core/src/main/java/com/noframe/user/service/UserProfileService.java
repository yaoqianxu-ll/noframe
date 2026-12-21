package com.noframe.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.service.ArticleService;
import com.noframe.article.vo.ArticleVO;
import com.noframe.chat.service.ChatPresenceService;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.vo.UserProfileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户主页：资料与已发布文章（仅登录用户可见）。
 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final SysUserMapper userMapper;
    private final BlogArticleMapper articleMapper;
    private final ArticleService articleService;
    private final ChatPresenceService chatPresenceService;
    private final UserLocationService userLocationService;

    public UserProfileVO getProfile(Long userId) {
        SysUser user = requireUser(userId);
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setBio(user.getBio());
        vo.setCreateTime(user.getCreateTime());
        boolean online = chatPresenceService.isOnline(user.getId());
        vo.setOnline(online);
        if (!online) {
            LocalDateTime lastOnline = chatPresenceService.lastOnlineTime(user.getId());
            vo.setLastOnlineTime(lastOnline != null ? lastOnline : user.getLastLoginTime());
        }
        Long count = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getAuthorId, user.getId())
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2));
        vo.setArticleCount(count == null ? 0L : count);
        vo.setLocation(userLocationService.resolve(userId));
        return vo;
    }

    /**
     * 获取公开名片：复用主页信息，但名片只需要在线状态，故清空最后在线时间。
     */
    public UserProfileVO getPublicCard(Long userId) {
        UserProfileVO vo = getProfile(userId);
        vo.setLastOnlineTime(null);
        return vo;
    }

    public PageResult<ArticleVO> pagePublishedArticles(Long userId, long page, long pageSize) {
        requireUser(userId);
        return articleService.pagePublishedByUser(userId, page, pageSize);
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }
}

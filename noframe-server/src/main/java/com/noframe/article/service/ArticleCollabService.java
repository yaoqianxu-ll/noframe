package com.noframe.article.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleCollaborator;
import com.noframe.article.entity.BlogArticleInvite;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleInviteMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.vo.ArticleCollaboratorVO;
import com.noframe.article.vo.ArticleInviteVO;
import com.noframe.article.vo.ArticleVO;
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

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 文章协作：邀请码、协作者管理。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleCollabService {

    private static final int CODE_MAX_USES = 20;
    private static final int CODE_EXPIRE_DAYS = 7;

    private final BlogArticleMapper articleMapper;
    private final BlogArticleCollaboratorMapper collaboratorMapper;
    private final BlogArticleInviteMapper inviteMapper;
    private final SysUserMapper userMapper;
    private final ArticleService articleService;
    private final NotificationService notificationService;
    private final StringRedisTemplate redisTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public ArticleInviteVO generate(Long articleId, Long userId) {
        BlogArticle article = getArticle(articleId);
        if (!Objects.equals(article.getAuthorId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有作者可以生成邀请码");
        }
        // 已有未过期的邀请码时直接复用，避免刷新/重复点击产生多份有效码
        ArticleInviteVO existing = activeInvite(articleId, userId);
        if (existing != null) {
            return existing;
        }
        String code = generateUniqueCode();
        LocalDateTime expiresTime = LocalDateTime.now().plusDays(CODE_EXPIRE_DAYS);
        BlogArticleInvite invite = new BlogArticleInvite();
        invite.setArticleId(articleId);
        invite.setInviterId(userId);
        invite.setCode(code);
        invite.setExpiresTime(expiresTime);
        invite.setMaxUses(CODE_MAX_USES);
        invite.setUsedCount(0);
        invite.setStatus(1);
        inviteMapper.insert(invite);
        cacheCode(code, articleId);
        return toVO(invite);
    }

    /**
     * 当前仍在有效期内的邀请码。刷新编辑页时用它恢复展示，过期后返回 null。
     */
    public ArticleInviteVO activeInvite(Long articleId, Long userId) {
        BlogArticle article = getArticle(articleId);
        if (!Objects.equals(article.getAuthorId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有作者可以查看邀请码");
        }
        BlogArticleInvite invite = inviteMapper.selectOne(new LambdaQueryWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getArticleId, articleId)
                .eq(BlogArticleInvite::getStatus, 1)
                .gt(BlogArticleInvite::getExpiresTime, LocalDateTime.now())
                .apply("used_count < max_uses")
                .orderByDesc(BlogArticleInvite::getId)
                .last("LIMIT 1"));
        return invite == null ? null : toVO(invite);
    }

    @Transactional
    public ArticleVO join(String code, Long userId) {
        checkJoinRate(userId);
        BlogArticleInvite invite = findInvite(code);
        LocalDateTime now = LocalDateTime.now();
        if (invite.getStatus() == null || invite.getStatus() != 1) {
            throw new BusinessException("邀请码已失效");
        }
        if (invite.getExpiresTime() == null || invite.getExpiresTime().isBefore(now)) {
            throw new BusinessException("邀请码已过期");
        }
        int maxUses = invite.getMaxUses() == null ? CODE_MAX_USES : invite.getMaxUses();
        int usedCount = invite.getUsedCount() == null ? 0 : invite.getUsedCount();
        if (usedCount >= maxUses) {
            throw new BusinessException("邀请码使用次数已达上限");
        }
        BlogArticle article = getArticle(invite.getArticleId());
        if (Objects.equals(article.getAuthorId(), userId)) {
            throw new BusinessException("不能加入自己的文章");
        }
        boolean exists = collaboratorMapper.exists(new LambdaQueryWrapper<BlogArticleCollaborator>()
                .eq(BlogArticleCollaborator::getArticleId, article.getId())
                .eq(BlogArticleCollaborator::getUserId, userId));
        if (exists) {
            throw new BusinessException("你已经是该文章的协作者");
        }
        BlogArticleCollaborator collaborator = new BlogArticleCollaborator();
        collaborator.setArticleId(article.getId());
        collaborator.setUserId(userId);
        collaborator.setRole("EDITOR");
        collaboratorMapper.insert(collaborator);

        int updated = inviteMapper.update(null, new LambdaUpdateWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getId, invite.getId())
                .lt(BlogArticleInvite::getUsedCount, maxUses)
                .setSql("used_count = used_count + 1"));
        if (updated == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "邀请码使用次数已达上限");
        }

        SysUser user = userMapper.selectById(userId);
        String nickname = user == null || user.getNickname() == null ? "新协作者" : user.getNickname();
        Set<Long> recipients = new LinkedHashSet<>();
        if (article.getAuthorId() != null) {
            recipients.add(article.getAuthorId());
        }
        recipients.addAll(collaboratorMapper.selectUserIdsByArticleId(article.getId()));
        recipients.remove(null);
        recipients.remove(userId);
        if (!recipients.isEmpty()) {
            // 作者与已有共创者都应知道新成员加入
            notificationService.createBatch(recipients, "ARTICLE_COLLAB", "新的文章协作者",
                    nickname + " 加入了文章《" + article.getTitle() + "》的协作",
                    "ARTICLE", article.getId(), "/studio/edit/" + article.getId());
        }
        return articleService.detailForUser(article.getId(), userId);
    }

    public List<ArticleCollaboratorVO> listCollaborators(Long articleId, Long userId) {
        BlogArticle article = getArticle(articleId);
        boolean readable = Objects.equals(article.getAuthorId(), userId)
                || collaboratorMapper.exists(new LambdaQueryWrapper<BlogArticleCollaborator>()
                        .eq(BlogArticleCollaborator::getArticleId, articleId)
                        .eq(BlogArticleCollaborator::getUserId, userId));
        if (!readable) {
            throw new BusinessException(ResultCode.FORBIDDEN, "你不是该文章的作者或协作者");
        }
        return collaboratorMapper.selectList(new LambdaQueryWrapper<BlogArticleCollaborator>()
                        .eq(BlogArticleCollaborator::getArticleId, articleId)
                        .orderByAsc(BlogArticleCollaborator::getId))
                .stream().map(this::toVO).toList();
    }

    /**
     * 公开文章详情页的共创者列表（作者 + 协作者）。
     */
    public List<ArticleCollaboratorVO> listPublicCollaborators(Long articleId) {
        BlogArticle article = getArticle(articleId);
        boolean published = article.getStatus() != null && article.getStatus() == 1
                && article.getReviewStatus() != null && article.getReviewStatus() == 2;
        if (!published) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        List<ArticleCollaboratorVO> result = new java.util.ArrayList<>(collaboratorMapper.selectList(
                        new LambdaQueryWrapper<BlogArticleCollaborator>()
                                .eq(BlogArticleCollaborator::getArticleId, articleId)
                                .orderByAsc(BlogArticleCollaborator::getId))
                .stream().map(this::toVO).toList());
        boolean ownerPresent = result.stream()
                .anyMatch(person -> Objects.equals(person.getUserId(), article.getAuthorId()));
        if (!ownerPresent && article.getAuthorId() != null) {
            SysUser author = userMapper.selectById(article.getAuthorId());
            if (author != null) {
                ArticleCollaboratorVO owner = new ArticleCollaboratorVO();
                owner.setUserId(author.getId());
                owner.setUsername(author.getUsername());
                owner.setNickname(author.getNickname());
                owner.setAvatar(author.getAvatar());
                owner.setRole("OWNER");
                owner.setCreateTime(article.getCreateTime());
                result.add(0, owner);
            }
        }
        return result;
    }

    @Transactional
    public void removeCollaborator(Long articleId, Long targetUserId, Long userId) {
        BlogArticle article = getArticle(articleId);
        if (!Objects.equals(article.getAuthorId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有作者可以移除协作者");
        }
        if (Objects.equals(article.getAuthorId(), targetUserId)) {
            throw new BusinessException("不能移除文章所有者");
        }
        collaboratorMapper.delete(new LambdaQueryWrapper<BlogArticleCollaborator>()
                .eq(BlogArticleCollaborator::getArticleId, articleId)
                .eq(BlogArticleCollaborator::getUserId, targetUserId)
                .ne(BlogArticleCollaborator::getRole, "OWNER"));
        // 移除协作者后使旧邀请码失效，避免被移除者立即用旧码重新加入
        inviteMapper.update(null, new LambdaUpdateWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getArticleId, articleId)
                .set(BlogArticleInvite::getStatus, 0));
        List<BlogArticleInvite> invites = inviteMapper.selectList(new LambdaQueryWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getArticleId, articleId));
        for (BlogArticleInvite invite : invites) {
            try {
                redisTemplate.delete(RedisKeys.articleInvite(invite.getCode()));
            } catch (RuntimeException e) {
                log.warn("清理文章邀请码缓存失败: {}", e.getMessage());
            }
        }
    }

    private void checkJoinRate(Long userId) {
        String key = RedisKeys.articleJoinRate(userId);
        try {
            Long attempts = redisTemplate.opsForValue().increment(key);
            if (attempts != null && attempts == 1L) {
                redisTemplate.expire(key, Duration.ofMinutes(1));
            }
            if (attempts != null && attempts > 10) {
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "邀请码尝试过于频繁，请稍后再试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("文章邀请码频率限制不可用: {}", e.getMessage());
        }
    }

    private BlogArticleInvite findInvite(String code) {
        String cacheKey = RedisKeys.articleInvite(code);
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached == null) {
                log.debug("文章邀请码缓存未命中: {}", code);
            }
        } catch (RuntimeException e) {
            log.warn("读取文章邀请码缓存失败，回源数据库: {}", e.getMessage());
        }
        BlogArticleInvite invite = inviteMapper.selectOne(new LambdaQueryWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getCode, code));
        if (invite == null) {
            throw new BusinessException("邀请码不存在或已失效");
        }
        return invite;
    }

    private String generateUniqueCode() {
        for (int i = 0; i < 20; i++) {
            String code = String.format("%06d", secureRandom.nextInt(1_000_000));
            if (!inviteMapper.exists(new LambdaQueryWrapper<BlogArticleInvite>()
                    .eq(BlogArticleInvite::getCode, code))) {
                return code;
            }
        }
        throw new BusinessException(ResultCode.INTERNAL_ERROR, "邀请码生成失败，请稍后重试");
    }

    private void cacheCode(String code, Long articleId) {
        try {
            redisTemplate.opsForValue().set(RedisKeys.articleInvite(code), String.valueOf(articleId),
                    Duration.ofDays(CODE_EXPIRE_DAYS));
        } catch (RuntimeException e) {
            log.warn("写入文章邀请码缓存失败: {}", e.getMessage());
        }
    }

    private BlogArticle getArticle(Long articleId) {
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    private ArticleInviteVO toVO(BlogArticleInvite invite) {
        ArticleInviteVO vo = new ArticleInviteVO();
        vo.setCode(invite.getCode());
        vo.setExpiresTime(invite.getExpiresTime());
        vo.setMaxUses(invite.getMaxUses());
        vo.setUsedCount(invite.getUsedCount());
        return vo;
    }

    private ArticleCollaboratorVO toVO(BlogArticleCollaborator collaborator) {
        ArticleCollaboratorVO vo = new ArticleCollaboratorVO();
        vo.setUserId(collaborator.getUserId());
        vo.setRole(collaborator.getRole());
        vo.setCreateTime(collaborator.getCreateTime());
        SysUser user = userMapper.selectById(collaborator.getUserId());
        if (user != null) {
            vo.setUsername(user.getUsername());
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }
}

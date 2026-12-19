package com.noframe.federation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.federation.entity.BlogApFollower;
import com.noframe.federation.mapper.BlogApFollowerMapper;
import com.noframe.federation.vo.AdminFollowerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 后台 ActivityPub 关注者管理。
 */
@Service
@RequiredArgsConstructor
public class FederationAdminService {

    private final BlogApFollowerMapper followerMapper;

    /**
     * 全部关注者列表（按创建时间倒序）。
     */
    public List<AdminFollowerVO> listFollowers() {
        return followerMapper.selectList(new LambdaQueryWrapper<BlogApFollower>()
                        .orderByDesc(BlogApFollower::getId))
                .stream().map(this::toVO).toList();
    }

    /**
     * 移除关注者。
     */
    @Transactional
    public void deleteFollower(Long id) {
        BlogApFollower follower = followerMapper.selectById(id);
        if (follower == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "关注者不存在");
        }
        followerMapper.deleteById(id);
    }

    private AdminFollowerVO toVO(BlogApFollower follower) {
        AdminFollowerVO vo = new AdminFollowerVO();
        vo.setId(follower.getId());
        vo.setActorId(follower.getActorId());
        vo.setUsername(follower.getUsername());
        vo.setDomain(follower.getDomain());
        vo.setInboxUrl(follower.getInboxUrl());
        vo.setSharedInboxUrl(follower.getSharedInboxUrl());
        vo.setStatus(follower.getStatus());
        vo.setCreateTime(follower.getCreateTime());
        return vo;
    }
}

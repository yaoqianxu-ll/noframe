package com.noframe.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.dto.NoticeRequest;
import com.noframe.notification.entity.SysNotice;
import com.noframe.notification.mapper.SysNoticeMapper;
import com.noframe.notification.vo.NoticeVO;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端公告 / 通知服务。
 */
@Service
@RequiredArgsConstructor
public class NoticeService {

    private final SysNoticeMapper noticeMapper;
    private final SysUserMapper userMapper;
    private final NotificationService notificationService;

    public PageResult<NoticeVO> page(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<SysNotice> wrapper = new LambdaQueryWrapper<SysNotice>()
                .orderByDesc(SysNotice::getId);
        if (status != null) {
            wrapper.eq(SysNotice::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(SysNotice::getTitle, keyword.trim());
        }
        Page<SysNotice> result = noticeMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public NoticeVO detail(Long id) {
        return toVO(getOrThrow(id));
    }

    @Transactional
    public NoticeVO create(NoticeRequest request, Long publisherId) {
        SysNotice notice = new SysNotice();
        applyRequest(notice, request);
        notice.setStatus(0);
        notice.setPublisherId(publisherId);
        noticeMapper.insert(notice);
        return toVO(notice);
    }

    @Transactional
    public NoticeVO update(Long id, NoticeRequest request) {
        SysNotice notice = getOrThrow(id);
        if (notice.getStatus() == null || notice.getStatus() != 0) {
            throw new BusinessException("只有草稿可以编辑");
        }
        applyRequest(notice, request);
        noticeMapper.updateById(notice);
        return toVO(notice);
    }

    @Transactional
    public void delete(Long id) {
        SysNotice notice = getOrThrow(id);
        if (notice.getStatus() == null || notice.getStatus() != 0) {
            throw new BusinessException("只有草稿可以删除");
        }
        noticeMapper.deleteById(id);
    }

    @Transactional
    public void publish(Long id, Long publisherId) {
        SysNotice notice = getOrThrow(id);
        if (notice.getStatus() != null && notice.getStatus() == 1) {
            throw new BusinessException("该通知已发布");
        }
        if (notice.getStatus() != null && notice.getStatus() == 2) {
            throw new BusinessException("已撤回的通知不能重复发布，请新建通知");
        }
        notice.setStatus(1);
        notice.setPublisherId(publisherId);
        notice.setPublishTime(LocalDateTime.now());
        noticeMapper.updateById(notice);

        List<Long> userIds = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                        .select(SysUser::getId)
                        .eq(SysUser::getStatus, 1))
                .stream().map(SysUser::getId).toList();
        notificationService.createBatch(userIds, "ANNOUNCEMENT", notice.getTitle(),
                notice.getContent() == null ? "" : notice.getContent(),
                "NOTICE", notice.getId(), "/notifications");
    }

    @Transactional
    public void withdraw(Long id) {
        SysNotice notice = getOrThrow(id);
        if (notice.getStatus() == null || notice.getStatus() != 1) {
            throw new BusinessException("只有已发布的通知可以撤回");
        }
        notice.setStatus(2);
        noticeMapper.updateById(notice);
    }

    private void applyRequest(SysNotice notice, NoticeRequest request) {
        notice.setTitle(request.getTitle().trim());
        notice.setContent(request.getContent() == null ? "" : request.getContent());
        notice.setType(StringUtils.hasText(request.getType()) ? request.getType() : "NOTICE");
    }

    private SysNotice getOrThrow(Long id) {
        SysNotice notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        return notice;
    }

    private NoticeVO toVO(SysNotice notice) {
        NoticeVO vo = new NoticeVO();
        vo.setId(notice.getId());
        vo.setTitle(notice.getTitle());
        vo.setContent(notice.getContent());
        vo.setType(notice.getType());
        vo.setStatus(notice.getStatus());
        vo.setPublisherId(notice.getPublisherId());
        if (notice.getPublisherId() != null) {
            SysUser publisher = userMapper.selectById(notice.getPublisherId());
            if (publisher != null) {
                vo.setPublisherName(publisher.getNickname());
            }
        }
        vo.setPublishTime(notice.getPublishTime());
        vo.setCreateTime(notice.getCreateTime());
        vo.setUpdateTime(notice.getUpdateTime());
        return vo;
    }
}

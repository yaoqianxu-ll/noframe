package com.noframe.site.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.site.dto.BannerRequest;
import com.noframe.site.dto.BannerSortRequest;
import com.noframe.site.entity.SysBanner;
import com.noframe.site.mapper.SysBannerMapper;
import com.noframe.site.vo.BannerVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Banner 管理与展示服务。
 */
@Service
@RequiredArgsConstructor
public class BannerService {

    private final SysBannerMapper bannerMapper;

    /**
     * 前台展示：状态启用且处于展示时间窗口内，按 sort 升序。
     */
    public List<BannerVO> listPublic(String position) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<SysBanner> wrapper = new LambdaQueryWrapper<SysBanner>()
                .eq(SysBanner::getPosition, position)
                .eq(SysBanner::getStatus, 1)
                .and(w -> w.isNull(SysBanner::getStartTime).or().le(SysBanner::getStartTime, now))
                .and(w -> w.isNull(SysBanner::getEndTime).or().ge(SysBanner::getEndTime, now))
                .orderByAsc(SysBanner::getSort)
                .orderByAsc(SysBanner::getId);
        return bannerMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public PageResult<BannerVO> page(long page, long pageSize, String position, Integer status) {
        LambdaQueryWrapper<SysBanner> wrapper = new LambdaQueryWrapper<SysBanner>()
                .orderByAsc(SysBanner::getSort)
                .orderByDesc(SysBanner::getId);
        if (StringUtils.hasText(position)) {
            wrapper.eq(SysBanner::getPosition, position);
        }
        if (status != null) {
            wrapper.eq(SysBanner::getStatus, status);
        }
        Page<SysBanner> result = bannerMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public BannerVO detail(Long id) {
        return toVO(getOrThrow(id));
    }

    @Transactional
    public BannerVO create(BannerRequest request) {
        SysBanner banner = new SysBanner();
        applyRequest(banner, request);
        if (banner.getSort() == null) {
            long count = bannerMapper.selectCount(new LambdaQueryWrapper<SysBanner>()
                    .eq(SysBanner::getPosition, request.getPosition()));
            banner.setSort((int) count + 1);
        }
        banner.setClickCount(0L);
        bannerMapper.insert(banner);
        return toVO(banner);
    }

    public BannerVO update(Long id, BannerRequest request) {
        SysBanner banner = getOrThrow(id);
        applyRequest(banner, request);
        bannerMapper.updateById(banner);
        return toVO(banner);
    }

    public void delete(Long id) {
        getOrThrow(id);
        bannerMapper.deleteById(id);
    }

    public void updateStatus(Long id, Integer status) {
        getOrThrow(id);
        bannerMapper.update(null, new LambdaUpdateWrapper<SysBanner>()
                .eq(SysBanner::getId, id)
                .set(SysBanner::getStatus, status));
    }

    @Transactional
    public void sort(BannerSortRequest request) {
        int sort = 1;
        for (Long id : request.getIds()) {
            bannerMapper.update(null, new LambdaUpdateWrapper<SysBanner>()
                    .eq(SysBanner::getId, id)
                    .set(SysBanner::getSort, sort++));
        }
    }

    public void recordClick(Long id) {
        int rows = bannerMapper.update(null, new LambdaUpdateWrapper<SysBanner>()
                .eq(SysBanner::getId, id)
                .setSql("click_count = click_count + 1"));
        if (rows == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Banner 不存在");
        }
    }

    private SysBanner getOrThrow(Long id) {
        SysBanner banner = bannerMapper.selectById(id);
        if (banner == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Banner 不存在");
        }
        return banner;
    }

    private void applyRequest(SysBanner banner, BannerRequest request) {
        banner.setTitle(request.getTitle());
        banner.setSubtitle(request.getSubtitle() == null ? "" : request.getSubtitle());
        banner.setImageUrl(request.getImageUrl() == null ? "" : request.getImageUrl());
        banner.setMobileImageUrl(request.getMobileImageUrl() == null ? "" : request.getMobileImageUrl());
        banner.setLinkUrl(request.getLinkUrl() == null ? "" : request.getLinkUrl());
        banner.setLinkTarget(request.getLinkTarget() == null ? "_self" : request.getLinkTarget());
        banner.setPosition(request.getPosition());
        banner.setStartTime(request.getStartTime());
        banner.setEndTime(request.getEndTime());
        banner.setSort(request.getSort());
        if (request.getStatus() != null) {
            banner.setStatus(request.getStatus());
        }
        if (banner.getId() == null && banner.getStatus() == null) {
            banner.setStatus(0);
        }
    }

    private BannerVO toVO(SysBanner banner) {
        BannerVO vo = new BannerVO();
        vo.setId(banner.getId());
        vo.setTitle(banner.getTitle());
        vo.setSubtitle(banner.getSubtitle());
        vo.setImageUrl(banner.getImageUrl());
        vo.setMobileImageUrl(banner.getMobileImageUrl());
        vo.setLinkUrl(banner.getLinkUrl());
        vo.setLinkTarget(banner.getLinkTarget());
        vo.setPosition(banner.getPosition());
        vo.setStartTime(banner.getStartTime());
        vo.setEndTime(banner.getEndTime());
        vo.setSort(banner.getSort());
        vo.setStatus(banner.getStatus());
        vo.setClickCount(banner.getClickCount());
        vo.setCreateTime(banner.getCreateTime());
        return vo;
    }
}

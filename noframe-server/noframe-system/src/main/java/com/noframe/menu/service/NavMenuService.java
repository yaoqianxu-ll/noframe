package com.noframe.menu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.menu.dto.NavMenuRequest;
import com.noframe.menu.dto.NavMenuSortRequest;
import com.noframe.menu.entity.SysNavMenu;
import com.noframe.menu.mapper.SysNavMenuMapper;
import com.noframe.menu.vo.NavMenuVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 前台导航菜单服务。
 */
@Service
@RequiredArgsConstructor
public class NavMenuService {

    private final SysNavMenuMapper navMenuMapper;

    /**
     * 前台展示：仅返回启用的菜单，按 sort 升序。
     */
    public List<NavMenuVO> listPublic() {
        return navMenuMapper.selectList(new LambdaQueryWrapper<SysNavMenu>()
                        .eq(SysNavMenu::getStatus, 1)
                        .orderByAsc(SysNavMenu::getSort)
                        .orderByAsc(SysNavMenu::getId))
                .stream().map(this::toVO).toList();
    }

    public List<NavMenuVO> listAll() {
        return navMenuMapper.selectList(new LambdaQueryWrapper<SysNavMenu>()
                        .orderByAsc(SysNavMenu::getSort)
                        .orderByAsc(SysNavMenu::getId))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public NavMenuVO create(NavMenuRequest request) {
        SysNavMenu menu = new SysNavMenu();
        applyRequest(menu, request);
        if (menu.getSort() == null) {
            long count = navMenuMapper.selectCount(null);
            menu.setSort((int) count + 1);
        }
        if (menu.getStatus() == null) {
            menu.setStatus(1);
        }
        navMenuMapper.insert(menu);
        return toVO(menu);
    }

    public NavMenuVO update(Long id, NavMenuRequest request) {
        SysNavMenu menu = getOrThrow(id);
        applyRequest(menu, request);
        navMenuMapper.updateById(menu);
        return toVO(menu);
    }

    public void delete(Long id) {
        getOrThrow(id);
        navMenuMapper.deleteById(id);
    }

    public void updateStatus(Long id, Integer status) {
        getOrThrow(id);
        navMenuMapper.update(null, new LambdaUpdateWrapper<SysNavMenu>()
                .eq(SysNavMenu::getId, id)
                .set(SysNavMenu::getStatus, status));
    }

    @Transactional
    public void sort(NavMenuSortRequest request) {
        int sort = 1;
        for (Long id : request.getIds()) {
            navMenuMapper.update(null, new LambdaUpdateWrapper<SysNavMenu>()
                    .eq(SysNavMenu::getId, id)
                    .set(SysNavMenu::getSort, sort++));
        }
    }

    private SysNavMenu getOrThrow(Long id) {
        SysNavMenu menu = navMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "菜单不存在");
        }
        return menu;
    }

    private void applyRequest(SysNavMenu menu, NavMenuRequest request) {
        menu.setLabel(request.getLabel().trim());
        menu.setPath(request.getPath().trim());
        menu.setIcon(request.getIcon() == null ? "" : request.getIcon().trim());
        menu.setGroupName(request.getGroupName() == null || request.getGroupName().isBlank()
                ? "main" : request.getGroupName().trim());
        if (request.getSort() != null) {
            menu.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            menu.setStatus(request.getStatus());
        }
    }

    private NavMenuVO toVO(SysNavMenu menu) {
        NavMenuVO vo = new NavMenuVO();
        vo.setId(menu.getId());
        vo.setLabel(menu.getLabel());
        vo.setPath(menu.getPath());
        vo.setIcon(menu.getIcon());
        vo.setGroupName(menu.getGroupName());
        vo.setSort(menu.getSort());
        vo.setStatus(menu.getStatus());
        vo.setCreateTime(menu.getCreateTime());
        vo.setUpdateTime(menu.getUpdateTime());
        return vo;
    }
}

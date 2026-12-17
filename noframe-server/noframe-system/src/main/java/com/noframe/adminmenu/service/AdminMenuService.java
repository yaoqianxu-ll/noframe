package com.noframe.adminmenu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.adminmenu.dto.AdminMenuRequest;
import com.noframe.adminmenu.dto.AdminMenuSortRequest;
import com.noframe.adminmenu.entity.SysAdminMenu;
import com.noframe.adminmenu.mapper.SysAdminMenuMapper;
import com.noframe.adminmenu.vo.AdminMenuVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 管理端（后台）菜单服务。
 * 数据表 sys_admin_menu 与前台导航 sys_nav_menu 完全隔离。
 */
@Service
@RequiredArgsConstructor
public class AdminMenuService {

    /**
     * 后台菜单管理自身的路由，禁止删除 / 隐藏 / 改路由，避免失去管理入口。
     */
    private static final String PROTECTED_ROUTE = "admin-menus";

    private final SysAdminMenuMapper adminMenuMapper;

    /**
     * 菜单树。onlyEnabled 为 true 时仅返回启用菜单，供后台侧边栏使用。
     */
    public List<AdminMenuVO> tree(boolean onlyEnabled) {
        List<SysAdminMenu> menus = adminMenuMapper.selectList(new LambdaQueryWrapper<SysAdminMenu>()
                .orderByAsc(SysAdminMenu::getSort)
                .orderByAsc(SysAdminMenu::getId));
        if (onlyEnabled) {
            menus = menus.stream().filter(menu -> Objects.equals(menu.getStatus(), 1)).toList();
        }

        Map<Long, AdminMenuVO> nodes = new LinkedHashMap<>();
        menus.forEach(menu -> nodes.put(menu.getId(), toVO(menu)));

        List<AdminMenuVO> roots = new ArrayList<>();
        for (SysAdminMenu menu : menus) {
            AdminMenuVO node = nodes.get(menu.getId());
            Long parentId = menu.getParentId();
            if (parentId == null || parentId == 0) {
                roots.add(node);
                continue;
            }
            // 父级被隐藏或不存在时，子菜单不单独提升为顶级菜单
            AdminMenuVO parent = nodes.get(parentId);
            if (parent != null) {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    @Transactional
    public AdminMenuVO create(AdminMenuRequest request) {
        Long parentId = normalizeParent(request.getParentId());
        String routeName = normalizeRoute(request.getRouteName());
        validateParent(parentId, null);
        validateRouteName(routeName, null);

        SysAdminMenu menu = new SysAdminMenu();
        menu.setParentId(parentId);
        menu.setLabel(request.getLabel().trim());
        menu.setRouteName(routeName);
        menu.setIcon(normalizeIcon(request.getIcon()));
        menu.setSort(request.getSort() == null ? nextSort(parentId) : request.getSort());
        menu.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        adminMenuMapper.insert(menu);
        return toVO(menu);
    }

    @Transactional
    public AdminMenuVO update(Long id, AdminMenuRequest request) {
        SysAdminMenu menu = getOrThrow(id);
        Long parentId = normalizeParent(request.getParentId());
        String routeName = normalizeRoute(request.getRouteName());
        boolean hasChildren = hasChildren(id);
        if (PROTECTED_ROUTE.equals(menu.getRouteName()) && !PROTECTED_ROUTE.equals(routeName)) {
            throw new BusinessException("内置菜单的路由标识不可修改");
        }
        if (hasChildren && parentId != null) {
            throw new BusinessException("包含子菜单的分组不能移动到子级");
        }
        if (hasChildren && routeName != null) {
            throw new BusinessException("包含子菜单的分组不能设置跳转路由");
        }
        validateParent(parentId, id);
        validateRouteName(routeName, id);

        menu.setParentId(parentId);
        menu.setLabel(request.getLabel().trim());
        menu.setRouteName(routeName);
        menu.setIcon(normalizeIcon(request.getIcon()));
        if (request.getSort() != null) {
            menu.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            menu.setStatus(request.getStatus());
        }
        adminMenuMapper.updateById(menu);
        return toVO(menu);
    }

    @Transactional
    public void delete(Long id) {
        SysAdminMenu menu = getOrThrow(id);
        if (PROTECTED_ROUTE.equals(menu.getRouteName())) {
            throw new BusinessException("内置菜单不可删除");
        }
        adminMenuMapper.delete(new LambdaQueryWrapper<SysAdminMenu>()
                .eq(SysAdminMenu::getParentId, id));
        adminMenuMapper.deleteById(id);
    }

    public void updateStatus(Long id, Integer status) {
        SysAdminMenu menu = getOrThrow(id);
        if (PROTECTED_ROUTE.equals(menu.getRouteName()) && status == 0) {
            throw new BusinessException("内置菜单不可隐藏");
        }
        adminMenuMapper.update(null, new LambdaUpdateWrapper<SysAdminMenu>()
                .eq(SysAdminMenu::getId, id)
                .set(SysAdminMenu::getStatus, status));
    }

    @Transactional
    public void sort(AdminMenuSortRequest request) {
        int sort = 1;
        for (Long id : request.getIds()) {
            adminMenuMapper.update(null, new LambdaUpdateWrapper<SysAdminMenu>()
                    .eq(SysAdminMenu::getId, id)
                    .set(SysAdminMenu::getSort, sort++));
        }
    }

    private boolean hasChildren(Long id) {
        return adminMenuMapper.selectCount(new LambdaQueryWrapper<SysAdminMenu>()
                .eq(SysAdminMenu::getParentId, id)) > 0;
    }

    private int nextSort(Long parentId) {
        LambdaQueryWrapper<SysAdminMenu> wrapper = new LambdaQueryWrapper<>();
        if (parentId == null) {
            wrapper.isNull(SysAdminMenu::getParentId);
        } else {
            wrapper.eq(SysAdminMenu::getParentId, parentId);
        }
        Long count = adminMenuMapper.selectCount(wrapper);
        return count.intValue() + 1;
    }

    private void validateParent(Long parentId, Long selfId) {
        if (parentId == null) {
            return;
        }
        if (parentId.equals(selfId)) {
            throw new BusinessException("父级菜单不能是自身");
        }
        SysAdminMenu parent = adminMenuMapper.selectById(parentId);
        if (parent == null) {
            throw new BusinessException("父级菜单不存在");
        }
        if (parent.getParentId() != null && parent.getParentId() != 0) {
            throw new BusinessException("后台菜单仅支持两级结构");
        }
        if (parent.getRouteName() != null && !parent.getRouteName().isBlank()) {
            throw new BusinessException("父级必须是分组菜单");
        }
    }

    private void validateRouteName(String routeName, Long selfId) {
        if (routeName == null) {
            return;
        }
        LambdaQueryWrapper<SysAdminMenu> wrapper = new LambdaQueryWrapper<SysAdminMenu>()
                .eq(SysAdminMenu::getRouteName, routeName);
        if (selfId != null) {
            wrapper.ne(SysAdminMenu::getId, selfId);
        }
        if (adminMenuMapper.selectCount(wrapper) > 0) {
            throw new BusinessException("路由标识已被其他菜单使用");
        }
    }

    private Long normalizeParent(Long parentId) {
        return parentId == null || parentId == 0 ? null : parentId;
    }

    private String normalizeRoute(String routeName) {
        return routeName == null || routeName.isBlank() ? null : routeName.trim();
    }

    private String normalizeIcon(String icon) {
        return icon == null ? "" : icon.trim();
    }

    private SysAdminMenu getOrThrow(Long id) {
        SysAdminMenu menu = adminMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "菜单不存在");
        }
        return menu;
    }

    private AdminMenuVO toVO(SysAdminMenu menu) {
        AdminMenuVO vo = new AdminMenuVO();
        vo.setId(menu.getId());
        vo.setParentId(menu.getParentId());
        vo.setLabel(menu.getLabel());
        vo.setRouteName(menu.getRouteName());
        vo.setIcon(menu.getIcon());
        vo.setSort(menu.getSort());
        vo.setStatus(menu.getStatus());
        vo.setCreateTime(menu.getCreateTime());
        vo.setUpdateTime(menu.getUpdateTime());
        return vo;
    }
}

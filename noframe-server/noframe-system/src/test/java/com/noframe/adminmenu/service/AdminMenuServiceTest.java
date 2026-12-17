package com.noframe.adminmenu.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.noframe.adminmenu.dto.AdminMenuRequest;
import com.noframe.adminmenu.entity.SysAdminMenu;
import com.noframe.adminmenu.mapper.SysAdminMenuMapper;
import com.noframe.adminmenu.vo.AdminMenuVO;
import com.noframe.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 后台菜单服务测试。
 */
@ExtendWith(MockitoExtension.class)
class AdminMenuServiceTest {

    @Mock
    private SysAdminMenuMapper adminMenuMapper;

    private AdminMenuService service;

    @BeforeEach
    void setUp() {
        service = new AdminMenuService(adminMenuMapper);
    }

    private SysAdminMenu menu(Long id, Long parentId, String label, String routeName, int status) {
        SysAdminMenu menu = new SysAdminMenu();
        menu.setId(id);
        menu.setParentId(parentId);
        menu.setLabel(label);
        menu.setRouteName(routeName);
        menu.setIcon("");
        menu.setSort(id.intValue());
        menu.setStatus(status);
        return menu;
    }

    private AdminMenuRequest request(String label, String routeName) {
        AdminMenuRequest request = new AdminMenuRequest();
        request.setLabel(label);
        request.setRouteName(routeName);
        return request;
    }

    @Test
    void treeShouldAttachChildrenToParent() {
        when(adminMenuMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                menu(1L, null, "内容管理", null, 1),
                menu(2L, 1L, "文章管理", "articles", 1)
        ));

        List<AdminMenuVO> tree = service.tree(false);

        assertEquals(1, tree.size());
        assertEquals("内容管理", tree.get(0).getLabel());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("articles", tree.get(0).getChildren().get(0).getRouteName());
    }

    @Test
    void enabledTreeShouldDropHiddenMenuAndItsChildren() {
        when(adminMenuMapper.selectList(any(Wrapper.class))).thenReturn(List.of(
                menu(1L, null, "内容管理", null, 0),
                menu(2L, 1L, "文章管理", "articles", 1)
        ));

        assertTrue(service.tree(true).isEmpty());
    }

    @Test
    void createShouldFillDefaultSortAndStatus() {
        when(adminMenuMapper.selectCount(any(Wrapper.class))).thenReturn(0L);

        AdminMenuVO vo = service.create(request("文章管理", "articles"));

        ArgumentCaptor<SysAdminMenu> captor = ArgumentCaptor.forClass(SysAdminMenu.class);
        verify(adminMenuMapper).insert(captor.capture());
        assertEquals(1, captor.getValue().getSort());
        assertEquals(1, captor.getValue().getStatus());
        assertEquals("articles", vo.getRouteName());
    }

    @Test
    void createShouldRejectDuplicateRouteName() {
        when(adminMenuMapper.selectCount(any(Wrapper.class))).thenReturn(1L);

        assertThrows(BusinessException.class, () -> service.create(request("文章管理", "articles")));
    }

    @Test
    void createChildShouldRejectPageAsParent() {
        SysAdminMenu page = menu(9L, null, "仪表盘", "dashboard", 1);
        when(adminMenuMapper.selectById(9L)).thenReturn(page);
        AdminMenuRequest request = request("子菜单", "articles");
        request.setParentId(9L);

        assertThrows(BusinessException.class, () -> service.create(request));
    }

    @Test
    void createChildShouldRejectMissingParent() {
        when(adminMenuMapper.selectById(9L)).thenReturn(null);
        AdminMenuRequest request = request("子菜单", "articles");
        request.setParentId(9L);

        assertThrows(BusinessException.class, () -> service.create(request));
    }

    @Test
    void deleteGroupShouldRemoveChildrenFirst() {
        when(adminMenuMapper.selectById(1L)).thenReturn(menu(1L, null, "内容管理", null, 1));

        service.delete(1L);

        verify(adminMenuMapper).delete(any(Wrapper.class));
        verify(adminMenuMapper).deleteById(1L);
    }

    @Test
    void updateShouldRejectMovingGroupWithChildren() {
        when(adminMenuMapper.selectById(1L)).thenReturn(menu(1L, null, "内容管理", null, 1));
        when(adminMenuMapper.selectCount(any(Wrapper.class))).thenReturn(1L);
        AdminMenuRequest request = request("内容管理", null);
        request.setParentId(2L);

        assertThrows(BusinessException.class, () -> service.update(1L, request));
    }

    @Test
    void deleteShouldRejectMenuManagerEntry() {
        when(adminMenuMapper.selectById(19L)).thenReturn(menu(19L, 7L, "后台菜单", "admin-menus", 1));

        assertThrows(BusinessException.class, () -> service.delete(19L));
    }

    @Test
    void hideShouldRejectMenuManagerEntry() {
        when(adminMenuMapper.selectById(19L)).thenReturn(menu(19L, 7L, "后台菜单", "admin-menus", 1));

        assertThrows(BusinessException.class, () -> service.updateStatus(19L, 0));
    }
}

package com.noframe.menu.service;

import com.noframe.common.exception.BusinessException;
import com.noframe.menu.dto.NavMenuRequest;
import com.noframe.menu.entity.SysNavMenu;
import com.noframe.menu.mapper.SysNavMenuMapper;
import com.noframe.menu.vo.NavMenuVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 前台导航菜单服务测试。
 */
@ExtendWith(MockitoExtension.class)
class NavMenuServiceTest {

    @Mock
    private SysNavMenuMapper navMenuMapper;

    private NavMenuService service;

    @BeforeEach
    void setUp() {
        service = new NavMenuService(navMenuMapper);
    }

    @Test
    void createShouldFillDefaultSortAndStatus() {
        NavMenuRequest request = new NavMenuRequest();
        request.setLabel("  Journal  ");
        request.setPath("  /journal  ");
        request.setIcon("  book-open  ");

        NavMenuVO vo = service.create(request);

        ArgumentCaptor<SysNavMenu> captor = ArgumentCaptor.forClass(SysNavMenu.class);
        verify(navMenuMapper).insert(captor.capture());
        SysNavMenu saved = captor.getValue();
        assertEquals("Journal", saved.getLabel());
        assertEquals("/journal", saved.getPath());
        assertEquals("book-open", saved.getIcon());
        assertEquals(1, saved.getSort());
        assertEquals(1, saved.getStatus());
        assertEquals("Journal", vo.getLabel());
    }

    @Test
    void updateShouldThrowWhenMenuMissing() {
        when(navMenuMapper.selectById(88L)).thenReturn(null);
        NavMenuRequest request = new NavMenuRequest();
        request.setLabel("Notes");
        request.setPath("/notes");

        assertThrows(BusinessException.class, () -> service.update(88L, request));
    }

    @Test
    void createShouldKeepExplicitSortAndStatus() {
        NavMenuRequest request = new NavMenuRequest();
        request.setLabel("Hidden");
        request.setPath("https://example.com");
        request.setSort(9);
        request.setStatus(0);

        service.create(request);

        ArgumentCaptor<SysNavMenu> captor = ArgumentCaptor.forClass(SysNavMenu.class);
        verify(navMenuMapper).insert(captor.capture());
        assertEquals(9, captor.getValue().getSort());
        assertEquals(0, captor.getValue().getStatus());
        assertEquals("", captor.getValue().getIcon());
    }

    @Test
    void deleteShouldThrowWhenMenuMissing() {
        when(navMenuMapper.selectById(any())).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.delete(7L));
    }
}

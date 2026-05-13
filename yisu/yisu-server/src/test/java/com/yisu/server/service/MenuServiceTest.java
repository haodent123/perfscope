package com.yisu.server.service;

import com.yisu.server.entity.SiteMenu;
import com.yisu.server.mapper.SiteMenuMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.annotation.DirtiesContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class MenuServiceTest {

    @Autowired
    private SiteMenuMapper menuMapper;

    @Autowired
    private SiteMenuService menuService;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCache() {
        if (cacheManager.getCache("menuTree") != null) {
            cacheManager.getCache("menuTree").clear();
        }
        menuMapper.delete(null);
    }

    @Test
    void getMenuTree_shouldReturnSortedTree() {
        // Insert root menus
        SiteMenu home = new SiteMenu();
        home.setLabel("首页");
        home.setLink("/");
        home.setSortOrder(1);
        menuMapper.insert(home);

        SiteMenu services = new SiteMenu();
        services.setLabel("产品服务");
        services.setLink("/services");
        services.setSortOrder(2);
        menuMapper.insert(services);

        // Insert child menus
        SiteMenu child1 = new SiteMenu();
        child1.setParentId(services.getId());
        child1.setLabel("企业服务");
        child1.setLink("/services/enterprise");
        child1.setSortOrder(1);
        menuMapper.insert(child1);

        SiteMenu child2 = new SiteMenu();
        child2.setParentId(services.getId());
        child2.setLabel("个人服务");
        child2.setLink("/services/personal");
        child2.setSortOrder(2);
        menuMapper.insert(child2);

        List<SiteMenu> tree = menuService.getMenuTree();

        assertNotNull(tree);
        assertEquals(2, tree.size());
        assertEquals("首页", tree.get(0).getLabel());
        assertEquals("产品服务", tree.get(1).getLabel());
        assertEquals(2, tree.get(1).getChildren().size());
        assertEquals("企业服务", tree.get(1).getChildren().get(0).getLabel());
        assertEquals("个人服务", tree.get(1).getChildren().get(1).getLabel());
    }

    @Test
    void getMenuTree_shouldExcludeDeletedMenus() {
        SiteMenu menu = new SiteMenu();
        menu.setLabel("测试");
        menu.setLink("/test");
        menu.setSortOrder(1);
        menuMapper.insert(menu);

        menuMapper.deleteById(menu.getId());

        List<SiteMenu> tree = menuService.getMenuTree();
        assertTrue(tree.isEmpty());
    }

    @Test
    void saveMenu_shouldInsertNewMenu() {
        SiteMenu menu = new SiteMenu();
        menu.setLabel("关于我们");
        menu.setLink("/about");
        menu.setSortOrder(3);

        menuService.saveMenu(menu);

        assertNotNull(menu.getId());
        SiteMenu saved = menuMapper.selectById(menu.getId());
        assertEquals("关于我们", saved.getLabel());
    }

    @Test
    void saveMenu_shouldUpdateExistingMenu() {
        SiteMenu menu = new SiteMenu();
        menu.setLabel("旧名称");
        menu.setLink("/old");
        menu.setSortOrder(1);
        menuMapper.insert(menu);

        menu.setLabel("新名称");
        menuService.saveMenu(menu);

        SiteMenu updated = menuMapper.selectById(menu.getId());
        assertEquals("新名称", updated.getLabel());
    }

    @Test
    void deleteMenu_shouldSoftDeleteMenuAndChildren() {
        SiteMenu parent = new SiteMenu();
        parent.setLabel("父菜单");
        parent.setLink("/parent");
        parent.setSortOrder(1);
        menuMapper.insert(parent);

        SiteMenu child = new SiteMenu();
        child.setParentId(parent.getId());
        child.setLabel("子菜单");
        child.setLink("/child");
        child.setSortOrder(1);
        menuMapper.insert(child);

        menuService.deleteMenu(parent.getId());

        assertNull(menuMapper.selectById(parent.getId()));
        assertNull(menuMapper.selectById(child.getId()));
    }
}

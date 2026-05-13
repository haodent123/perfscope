package com.yisu.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yisu.server.entity.SiteMenu;
import com.yisu.server.mapper.SiteMenuMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SiteMenuService {

    @Autowired
    private SiteMenuMapper menuMapper;

    @Cacheable("menuTree")
    public List<SiteMenu> getMenuTree() {
        List<SiteMenu> allMenus = menuMapper.selectList(
                new QueryWrapper<SiteMenu>().orderByAsc("sort_order")
        );
        return buildTree(allMenus);
    }

    private List<SiteMenu> buildTree(List<SiteMenu> allMenus) {
        List<SiteMenu> roots = new ArrayList<>();
        for (SiteMenu menu : allMenus) {
            if (menu.getParentId() == null || menu.getParentId() == 0) {
                roots.add(menu);
            }
        }
        for (SiteMenu root : roots) {
            root.setChildren(findChildren(root.getId(), allMenus));
        }
        return roots;
    }

    private List<SiteMenu> findChildren(Long parentId, List<SiteMenu> allMenus) {
        List<SiteMenu> children = allMenus.stream()
                .filter(m -> parentId != null && parentId.equals(m.getParentId()))
                .sorted(Comparator.comparing(SiteMenu::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        for (SiteMenu child : children) {
            child.setChildren(findChildren(child.getId(), allMenus));
        }
        return children;
    }

    @CacheEvict(value = "menuTree", allEntries = true)
    public void saveMenu(SiteMenu menu) {
        if (menu.getId() == null) {
            menuMapper.insert(menu);
        } else {
            menuMapper.updateById(menu);
        }
    }

    @CacheEvict(value = "menuTree", allEntries = true)
    public void deleteMenu(Long id) {
        deleteMenuRecursive(id);
    }

    private void deleteMenuRecursive(Long id) {
        menuMapper.deleteById(id);
        List<SiteMenu> children = menuMapper.selectList(
                new QueryWrapper<SiteMenu>().eq("parent_id", id)
        );
        for (SiteMenu child : children) {
            deleteMenuRecursive(child.getId());
        }
    }
}

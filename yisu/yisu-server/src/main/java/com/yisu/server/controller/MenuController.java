package com.yisu.server.controller;

import com.yisu.server.entity.SiteMenu;
import com.yisu.server.service.SiteMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/config/menu")
@CrossOrigin(origins = "*")
public class MenuController {

    @Autowired
    private SiteMenuService menuService;

    @GetMapping("/tree")
    public List<SiteMenu> getMenuTree() {
        return menuService.getMenuTree();
    }

    @PostMapping
    public void saveMenu(@RequestBody SiteMenu menu) {
        menuService.saveMenu(menu);
    }

    @PutMapping("/{id}")
    public void updateMenu(@PathVariable Long id, @RequestBody SiteMenu menu) {
        menu.setId(id);
        menuService.saveMenu(menu);
    }

    @DeleteMapping("/{id}")
    public void deleteMenu(@PathVariable Long id) {
        menuService.deleteMenu(id);
    }
}

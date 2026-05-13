package com.yisu.server.controller;

import com.yisu.server.service.ThemeConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/config")
@CrossOrigin(origins = "*")
public class ThemeController {

    @Autowired
    private ThemeConfigService themeConfigService;

    @GetMapping("/theme")
    public Map<String, Object> getThemeConfig() {
        return themeConfigService.getThemeConfig();
    }
}

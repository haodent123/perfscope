package com.yisu.server.service;

import com.yisu.server.entity.SiteConfig;
import com.yisu.server.mapper.SiteConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ThemeConfigServiceTest {

    @Autowired
    private SiteConfigMapper configMapper;

    @Autowired
    private ThemeConfigService themeConfigService;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCache() {
        if (cacheManager.getCache("themeConfig") != null) {
            cacheManager.getCache("themeConfig").clear();
        }
        configMapper.delete(null);
    }

    @Test
    void getThemeConfig_shouldReturnCorrectStructure() {
        // active_theme
        SiteConfig activeTheme = new SiteConfig();
        activeTheme.setConfigType("active_theme");
        activeTheme.setConfigKey("current");
        activeTheme.setConfigValue("default-dark");
        configMapper.insert(activeTheme);

        // css_var entries
        SiteConfig primary = new SiteConfig();
        primary.setConfigType("css_var");
        primary.setConfigKey("--primary");
        primary.setConfigValue("#1D4ED8");
        configMapper.insert(primary);

        SiteConfig accent = new SiteConfig();
        accent.setConfigType("css_var");
        accent.setConfigKey("--accent");
        accent.setConfigValue("#0EA5E9");
        configMapper.insert(accent);

        // button_preset entries
        SiteConfig btnPrimary = new SiteConfig();
        btnPrimary.setConfigType("button_preset");
        btnPrimary.setConfigKey("primary");
        btnPrimary.setConfigValue("{\"bg\":\"blue\"}");
        configMapper.insert(btnPrimary);

        SiteConfig btnOutline = new SiteConfig();
        btnOutline.setConfigType("button_preset");
        btnOutline.setConfigKey("outline");
        btnOutline.setConfigValue("{\"bg\":\"transparent\"}");
        configMapper.insert(btnOutline);

        Map<String, Object> theme = themeConfigService.getThemeConfig();

        assertNotNull(theme);
        assertEquals("default-dark", theme.get("preset"));

        @SuppressWarnings("unchecked")
        Map<String, String> cssVars = (Map<String, String>) theme.get("cssVars");
        assertNotNull(cssVars);
        assertEquals("#1D4ED8", cssVars.get("--primary"));
        assertEquals("#0EA5E9", cssVars.get("--accent"));

        @SuppressWarnings("unchecked")
        Map<String, Object> buttons = (Map<String, Object>) theme.get("buttons");
        assertNotNull(buttons);
        @SuppressWarnings("unchecked")
        Map<String, Object> primaryBtn = (Map<String, Object>) buttons.get("primary");
        assertEquals("blue", primaryBtn.get("bg"));
        @SuppressWarnings("unchecked")
        Map<String, Object> outlineBtn = (Map<String, Object>) buttons.get("outline");
        assertEquals("transparent", outlineBtn.get("bg"));
    }

    @Test
    void getThemeConfig_shouldReturnEmptyMapsWhenNoData() {
        Map<String, Object> theme = themeConfigService.getThemeConfig();

        assertNotNull(theme);
        assertNull(theme.get("preset"));
        @SuppressWarnings("unchecked")
        Map<String, String> cssVars = (Map<String, String>) theme.get("cssVars");
        assertTrue(cssVars.isEmpty());
        @SuppressWarnings("unchecked")
        Map<String, Object> buttons = (Map<String, Object>) theme.get("buttons");
        assertTrue(buttons.isEmpty());
    }
}

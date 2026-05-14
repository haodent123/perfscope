package com.yisu.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yisu.server.entity.SiteConfig;
import com.yisu.server.mapper.SiteConfigMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ThemeConfigService {

    @Autowired
    private SiteConfigMapper configMapper;

    @Cacheable("themeConfig")
    public Map<String, Object> getThemeConfig() {
        Map<String, Object> result = new HashMap<>();

        // preset
        SiteConfig activeTheme = configMapper.selectOne(
                new QueryWrapper<SiteConfig>()
                        .eq("config_type", "active_theme")
        );
        if (activeTheme != null) {
            result.put("preset", activeTheme.getConfigValue());
        }

        // cssVars
        List<SiteConfig> cssVars = configMapper.selectList(
                new QueryWrapper<SiteConfig>()
                        .eq("config_type", "css_var")
        );
        Map<String, String> cssVarMap = new HashMap<>();
        for (SiteConfig config : cssVars) {
            cssVarMap.put(config.getConfigKey(), config.getConfigValue());
        }
        result.put("cssVars", cssVarMap);

        // buttons — parse JSON string values into objects
        List<SiteConfig> buttons = configMapper.selectList(
                new QueryWrapper<SiteConfig>()
                        .eq("config_type", "button_preset")
        );
        ObjectMapper objectMapper = new ObjectMapper();
        Map<String, Object> buttonMap = new HashMap<>();
        for (SiteConfig config : buttons) {
            String raw = config.getConfigValue();
            try {
                Map<String, Object> parsed = objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
                buttonMap.put(config.getConfigKey(), parsed);
            } catch (Exception e) {
                buttonMap.put(config.getConfigKey(), raw);
            }
        }
        result.put("buttons", buttonMap);

        return result;
    }
}

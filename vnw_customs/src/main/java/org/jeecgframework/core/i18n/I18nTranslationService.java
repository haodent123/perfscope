package org.jeecgframework.core.i18n;

import org.apache.log4j.Logger;
import org.jeecgframework.core.i18n.api.TranslationApiClient;
import org.jeecgframework.core.i18n.cache.TranslationCache;
import org.jeecgframework.core.i18n.config.TranslationProperties;
import org.jeecgframework.core.i18n.template.TemplateMatcher;
import org.jeecgframework.core.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class I18nTranslationService {

    private static final Logger logger = Logger.getLogger(I18nTranslationService.class);

    @Autowired
    private TranslationCache cache;

    @Autowired
    private TemplateMatcher templateMatcher;

    @Autowired
    private TranslationApiClient apiClient;

    @Autowired
    private TranslationProperties properties;

    @Autowired
    private AsyncTranslationSaver asyncSaver;

    public String translate(String message, String langCode) {
        if (StringUtil.isEmpty(message)) {
            return message;
        }
        if ("zh-cn".equals(langCode)) {
            return message;
        }

        String cacheKey = message + "_" + langCode;

        // 第 1 级：精确匹配
        String cached = cache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        // 第 2 级：模板匹配
        if (properties.isTemplateEnabled()) {
            String templateResult = templateMatcher.match(message, langCode);
            if (templateResult != null) {
                cache.put(cacheKey, templateResult);
                return templateResult;
            }
        }

        // 第 3 级：API 翻译
        if (properties.isApiEnabled()) {
            String apiResult = apiClient.translate(message, "zh", mapLangCode(langCode));
            if (apiResult != null && !apiResult.equals(message)) {
                cache.put(cacheKey, apiResult);
                asyncSaver.add(cacheKey, apiResult, langCode);
                return apiResult;
            }
        }

        return message;
    }

    public String findByKey(String langKey, String langCode) {
        String cacheKey = langKey + "_" + langCode;
        return cache.get(cacheKey);
    }

    private String mapLangCode(String langCode) {
        if ("vi-VN".equals(langCode)) {
            return "vie";
        }
        if ("en".equals(langCode)) {
            return "en";
        }
        return "auto";
    }
}

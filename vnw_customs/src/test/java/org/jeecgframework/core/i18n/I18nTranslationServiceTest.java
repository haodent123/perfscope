package org.jeecgframework.core.i18n;

import org.jeecgframework.core.i18n.api.TranslationApiClient;
import org.jeecgframework.core.i18n.cache.TranslationCache;
import org.jeecgframework.core.i18n.config.TranslationProperties;
import org.jeecgframework.core.i18n.template.TemplateMatcher;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class I18nTranslationServiceTest {

    private I18nTranslationService service;
    private TranslationCache cache;
    private TranslationProperties properties;

    @Before
    public void setUp() {
        cache = new TranslationCache();
        cache.clear();

        properties = new TranslationProperties();
        properties.setEnabled(true);
        properties.setApiEnabled(true);
        properties.setTemplateEnabled(true);
        properties.setTimeout(3000);

        TemplateMatcher templateMatcher = new TemplateMatcher();
        templateMatcher.init();

        TranslationApiClient apiClient = new TranslationApiClient() {
            @Override
            public String translate(String text, String sourceLang, String targetLang) {
                return text;
            }
        };

        service = new I18nTranslationService();
        injectField(service, "cache", cache);
        injectField(service, "templateMatcher", templateMatcher);
        injectField(service, "apiClient", apiClient);
        injectField(service, "properties", properties);
    }

    private void injectField(Object target, String fieldName, Object value) {
        try {
            java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void testTranslateZhCnReturnsOriginal() {
        String result = service.translate("操作成功", "zh-cn");
        assertEquals("操作成功", result);
    }

    @Test
    public void testTranslateFromCache() {
        cache.put("操作成功_en", "Operation successful");
        String result = service.translate("操作成功", "en");
        assertEquals("Operation successful", result);
    }

    @Test
    public void testTranslateByTemplate() {
        String result = service.translate("币制删除成功", "en");
        assertEquals("币制 deleted successfully", result);
    }

    @Test
    public void testTranslateNoMatchReturnsOriginal() {
        String result = service.translate("完全不匹配的任何文本123", "en");
        assertEquals("完全不匹配的任何文本123", result);
    }

    @Test
    public void testTranslateWithNullMessage() {
        String result = service.translate(null, "en");
        assertNull(result);
    }

    @Test
    public void testFindByKey() {
        cache.put("common.operate.success_en", "Operation successful");
        String result = service.findByKey("common.operate.success", "en");
        assertEquals("Operation successful", result);
    }
}

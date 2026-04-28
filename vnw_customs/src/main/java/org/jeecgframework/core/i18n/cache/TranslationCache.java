package org.jeecgframework.core.i18n.cache;

import net.sf.ehcache.Cache;
import net.sf.ehcache.CacheManager;
import net.sf.ehcache.Element;
import org.jeecgframework.core.util.StringUtil;
import org.springframework.stereotype.Component;

@Component
public class TranslationCache {

    private static final String CACHE_NAME = "i18nTranslationCache";

    private CacheManager cacheManager;

    public TranslationCache() {
        this.cacheManager = CacheManager.getInstance();
    }

    public String get(String key) {
        if (StringUtil.isEmpty(key)) {
            return null;
        }

        // 第 1 层：Ehcache 本地缓存
        Cache cache = cacheManager.getCache(CACHE_NAME);
        if (cache != null) {
            Element element = cache.get(key);
            if (element != null) {
                return (String) element.getObjectValue();
            }
        }

        // 第 2 层：JEECG 多语言缓存（t_s_muti_lang 表）
        String mutiLangValue = getMutiLanSafely(key);
        if (StringUtil.isNotEmpty(mutiLangValue)) {
            put(key, mutiLangValue);
            return mutiLangValue;
        }

        return null;
    }

    /**
     * 安全地调用 ResourceUtil.getMutiLan，避免在 Spring 上下文未初始化时触发其静态初始化块异常
     */
    private String getMutiLanSafely(String key) {
        try {
            Class<?> resourceUtilClass = Class.forName("org.jeecgframework.core.util.ResourceUtil", false, this.getClass().getClassLoader());
            Object result = resourceUtilClass.getMethod("getMutiLan", String.class).invoke(null, key);
            return (String) result;
        } catch (ExceptionInInitializerError | NoClassDefFoundError e) {
            // Spring 上下文未初始化时（如单元测试），跳过 JEECG 缓存层
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public void put(String key, String value) {
        if (StringUtil.isEmpty(key) || value == null) {
            return;
        }
        Cache cache = cacheManager.getCache(CACHE_NAME);
        if (cache != null) {
            cache.put(new Element(key, value));
        }
    }

    public void clear() {
        Cache cache = cacheManager.getCache(CACHE_NAME);
        if (cache != null) {
            cache.removeAll();
        }
    }
}

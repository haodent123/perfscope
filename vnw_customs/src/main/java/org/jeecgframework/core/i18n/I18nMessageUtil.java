package org.jeecgframework.core.i18n;

import org.jeecgframework.core.util.StringUtil;
import org.springframework.web.context.ContextLoader;
import org.springframework.web.context.WebApplicationContext;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

public class I18nMessageUtil {

    private static I18nTranslationService translationService;

    private static I18nTranslationService getService() {
        if (translationService == null) {
            WebApplicationContext context = ContextLoader.getCurrentWebApplicationContext();
            if (context != null) {
                translationService = context.getBean(I18nTranslationService.class);
            }
        }
        return translationService;
    }

    public static String translate(String message) {
        if (StringUtil.isEmpty(message)) {
            return message;
        }
        String langCode = getCurrentLang();
        I18nTranslationService service = getService();
        if (service == null) {
            return message;
        }
        return service.translate(message, langCode);
    }

    public static String get(String langKey, Object... args) {
        String langCode = getCurrentLang();
        I18nTranslationService service = getService();
        if (service == null) {
            return langKey;
        }
        String template = service.findByKey(langKey, langCode);
        if (StringUtil.isEmpty(template)) {
            template = langKey;
        }
        if (args != null && args.length > 0) {
            return String.format(template, args);
        }
        return template;
    }

    public static String getCurrentLang() {
        try {
            HttpServletRequest request = getCurrentRequest();
            if (request != null) {
                HttpSession session = request.getSession(false);
                if (session != null) {
                    Object lang = session.getAttribute("lang");
                    if (lang != null) {
                        return (String) lang;
                    }
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return "zh-cn";
    }

    private static HttpServletRequest getCurrentRequest() {
        try {
            Class<?> clazz = Class.forName("org.jeecgframework.core.util.ContextHolderUtils");
            Object result = clazz.getMethod("getRequest").invoke(null);
            return (HttpServletRequest) result;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean containsChinese(String str) {
        if (StringUtil.isEmpty(str)) {
            return false;
        }
        for (char c : str.toCharArray()) {
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS) {
                return true;
            }
        }
        return false;
    }
}

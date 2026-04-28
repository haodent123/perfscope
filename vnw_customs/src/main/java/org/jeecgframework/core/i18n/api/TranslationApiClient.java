package org.jeecgframework.core.i18n.api;

public interface TranslationApiClient {
    String translate(String text, String sourceLang, String targetLang);
}

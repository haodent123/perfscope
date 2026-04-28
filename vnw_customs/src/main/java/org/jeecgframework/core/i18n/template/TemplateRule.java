package org.jeecgframework.core.i18n.template;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TemplateRule {

    private String key;
    private Pattern pattern;
    private Map<String, String> templates;

    public TemplateRule(String key, String regex, Map<String, String> templates) {
        this.key = key;
        this.pattern = Pattern.compile(regex);
        this.templates = templates;
    }

    public Matcher match(String message) {
        return pattern.matcher(message);
    }

    public boolean isMatch(String message) {
        return pattern.matcher(message).matches();
    }

    public String getTemplate(String langCode) {
        return templates.get(langCode);
    }

    public String getKey() {
        return key;
    }

    public Pattern getPattern() {
        return pattern;
    }
}

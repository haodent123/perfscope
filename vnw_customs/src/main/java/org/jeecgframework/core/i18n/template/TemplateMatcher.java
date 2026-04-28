package org.jeecgframework.core.i18n.template;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.log4j.Logger;
import org.jeecgframework.core.util.StringUtil;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;

@Component
public class TemplateMatcher {

    private static final Logger logger = Logger.getLogger(TemplateMatcher.class);
    private List<TemplateRule> rules = new ArrayList<>();

    @PostConstruct
    public void init() {
        loadTemplates();
    }

    private void loadTemplates() {
        try {
            ClassPathResource resource = new ClassPathResource("i18n/templates.json");
            BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();

            JSONArray array = JSON.parseArray(sb.toString());
            for (int i = 0; i < array.size(); i++) {
                JSONObject obj = array.getJSONObject(i);
                String key = obj.getString("key");
                String pattern = obj.getString("pattern");
                JSONObject templatesObj = obj.getJSONObject("templates");

                Map<String, String> templates = new HashMap<>();
                for (String langCode : templatesObj.keySet()) {
                    templates.put(langCode, templatesObj.getString(langCode));
                }

                rules.add(new TemplateRule(key, pattern, templates));
            }

            logger.info("Loaded " + rules.size() + " template rules");
        } catch (Exception e) {
            logger.error("Failed to load template rules", e);
        }
    }

    public String match(String message, String langCode) {
        if (StringUtil.isEmpty(message) || StringUtil.isEmpty(langCode)) {
            return null;
        }

        for (TemplateRule rule : rules) {
            Matcher matcher = rule.match(message);
            if (matcher.matches()) {
                String template = rule.getTemplate(langCode);
                if (StringUtil.isNotEmpty(template)) {
                    return fillTemplate(template, matcher);
                }
            }
        }

        return null;
    }

    private String fillTemplate(String template, Matcher matcher) {
        String result = template;
        for (int i = 1; i <= matcher.groupCount(); i++) {
            String value = matcher.group(i);
            if (value != null) {
                result = result.replace("{" + (i - 1) + "}", value);
            }
        }
        return result;
    }

    public List<TemplateRule> getRules() {
        return rules;
    }
}

package org.jeecgframework.core.i18n.aspect;

import org.apache.log4j.Logger;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.jeecgframework.core.common.model.json.AjaxJson;
import org.jeecgframework.core.i18n.I18nMessageUtil;
import org.jeecgframework.core.i18n.config.TranslationProperties;
import org.jeecgframework.core.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class I18nResponseAspect {

    private static final Logger logger = Logger.getLogger(I18nResponseAspect.class);

    @Autowired
    private TranslationProperties properties;

    @AfterReturning(
        pointcut = "(@annotation(org.springframework.web.bind.annotation.ResponseBody) || " +
                   "@annotation(org.springframework.web.bind.annotation.RestController)) && " +
                   "(execution(* com.jeecg..*Controller.*(..)) || " +
                   "execution(* org.jeecgframework..*Controller.*(..)))",
        returning = "result")
    public void translateAjaxJson(Object result) {
        if (!properties.isEnabled()) {
            return;
        }

        if (result instanceof AjaxJson) {
            AjaxJson ajax = (AjaxJson) result;
            String msg = ajax.getMsg();
            if (StringUtil.isNotEmpty(msg) && I18nMessageUtil.containsChinese(msg)) {
                try {
                    String translated = I18nMessageUtil.translate(msg);
                    ajax.setMsg(translated);
                } catch (Exception e) {
                    logger.error("Translation failed for message: " + msg, e);
                }
            }
        }
    }
}

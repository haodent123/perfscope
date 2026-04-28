package org.jeecgframework.core.i18n.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TranslationProperties {

    @Value("${i18n.translation.enabled:true}")
    private boolean enabled;

    @Value("${i18n.translation.api-enabled:true}")
    private boolean apiEnabled;

    @Value("${i18n.translation.template-enabled:true}")
    private boolean templateEnabled;

    @Value("${i18n.translation.timeout:3000}")
    private long timeout;

    @Value("${i18n.translation.baidu.app-id:}")
    private String baiduAppId;

    @Value("${i18n.translation.baidu.secret-key:}")
    private String baiduSecretKey;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public boolean isApiEnabled() { return apiEnabled; }
    public void setApiEnabled(boolean apiEnabled) { this.apiEnabled = apiEnabled; }
    public boolean isTemplateEnabled() { return templateEnabled; }
    public void setTemplateEnabled(boolean templateEnabled) { this.templateEnabled = templateEnabled; }
    public long getTimeout() { return timeout; }
    public void setTimeout(long timeout) { this.timeout = timeout; }
    public String getBaiduAppId() { return baiduAppId; }
    public void setBaiduAppId(String baiduAppId) { this.baiduAppId = baiduAppId; }
    public String getBaiduSecretKey() { return baiduSecretKey; }
    public void setBaiduSecretKey(String baiduSecretKey) { this.baiduSecretKey = baiduSecretKey; }
}

package org.jeecgframework.core.i18n;

import org.jeecgframework.core.i18n.api.BaiduTranslationClient;
import org.jeecgframework.core.i18n.config.TranslationProperties;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class BaiduTranslationClientTest {

    private BaiduTranslationClient client;
    private TranslationProperties properties;

    @Before
    public void setUp() {
        properties = new TranslationProperties();
        properties.setBaiduAppId("");
        properties.setBaiduSecretKey("");
        properties.setTimeout(3000);

        client = new BaiduTranslationClient();
        // 使用反射注入 properties（因为没有 mockito）
        try {
            java.lang.reflect.Field field = BaiduTranslationClient.class.getDeclaredField("properties");
            field.setAccessible(true);
            field.set(client, properties);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void testTranslateWithEmptyCredentials() {
        String result = client.translate("你好", "zh", "en");
        assertEquals("你好", result); // 未配置密钥，返回原文
    }

    @Test
    public void testTranslateWithEmptyText() {
        String result = client.translate("", "zh", "en");
        assertEquals("", result);
    }

    @Test
    public void testTranslateWithLongText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5001; i++) {
            sb.append("a");
        }
        String result = client.translate(sb.toString(), "zh", "en");
        assertEquals(sb.toString(), result); // 超长文本返回原文
    }
}

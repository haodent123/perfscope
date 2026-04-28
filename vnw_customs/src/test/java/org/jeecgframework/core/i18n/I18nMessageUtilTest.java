package org.jeecgframework.core.i18n;

import org.junit.Test;

import static org.junit.Assert.*;

public class I18nMessageUtilTest {

    @Test
    public void testContainsChinese() {
        assertTrue(I18nMessageUtil.containsChinese("操作成功"));
        assertTrue(I18nMessageUtil.containsChinese("Hello 世界"));
        assertFalse(I18nMessageUtil.containsChinese("Hello World"));
        assertFalse(I18nMessageUtil.containsChinese(""));
        assertFalse(I18nMessageUtil.containsChinese(null));
    }

    @Test
    public void testTranslateWithNull() {
        String result = I18nMessageUtil.translate(null);
        assertNull(result);
    }

    @Test
    public void testTranslateWithEmpty() {
        String result = I18nMessageUtil.translate("");
        assertEquals("", result);
    }

    @Test
    public void testGetWithNoService() {
        String result = I18nMessageUtil.get("common.operate.success");
        assertEquals("common.operate.success", result);
    }
}

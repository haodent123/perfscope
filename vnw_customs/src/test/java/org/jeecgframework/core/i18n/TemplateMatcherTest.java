package org.jeecgframework.core.i18n;

import org.jeecgframework.core.i18n.template.TemplateMatcher;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class TemplateMatcherTest {

    private TemplateMatcher matcher;

    @Before
    public void setUp() {
        matcher = new TemplateMatcher();
        matcher.init();
    }

    @Test
    public void testMatchDeleteSuccess() {
        String result = matcher.match("币制删除成功", "en");
        assertEquals("币制 deleted successfully", result);
    }

    @Test
    public void testMatchDeleteSuccessVietnamese() {
        String result = matcher.match("币制删除成功", "vi-VN");
        assertEquals("币制 đã xóa thành công", result);
    }

    @Test
    public void testMatchUpdateSuccess() {
        String result = matcher.match("原产地更新成功", "en");
        assertEquals("原产地 updated successfully", result);
    }

    @Test
    public void testMatchImportSuccess() {
        String result = matcher.match("文件导入成功", "en");
        assertEquals("File imported successfully", result);
    }

    @Test
    public void testNoMatch() {
        String result = matcher.match("自定义不匹配的文本", "en");
        assertNull(result);
    }

    @Test
    public void testRulesLoaded() {
        assertTrue(matcher.getRules().size() > 0);
    }
}

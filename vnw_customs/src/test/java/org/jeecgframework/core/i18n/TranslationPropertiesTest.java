package org.jeecgframework.core.i18n;

import org.jeecgframework.core.i18n.config.TranslationProperties;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.web.WebAppConfiguration;

import static org.junit.Assert.*;

@RunWith(SpringJUnit4ClassRunner.class)
@WebAppConfiguration
@ContextConfiguration(locations = {"classpath*:spring*.xml"})
public class TranslationPropertiesTest {

    @Autowired
    private TranslationProperties properties;

    @Test
    public void testDefaultValues() {
        assertNotNull(properties);
        assertTrue(properties.isEnabled());
        assertTrue(properties.isApiEnabled());
        assertTrue(properties.isTemplateEnabled());
        assertEquals(3000L, properties.getTimeout());
    }
}

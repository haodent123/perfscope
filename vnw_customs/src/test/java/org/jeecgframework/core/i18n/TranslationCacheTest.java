package org.jeecgframework.core.i18n;

import org.jeecgframework.core.i18n.cache.TranslationCache;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class TranslationCacheTest {

    private TranslationCache cache;

    @Before
    public void setUp() {
        cache = new TranslationCache();
        cache.clear();
    }

    @Test
    public void testPutAndGet() {
        cache.put("test_key", "test_value");
        String value = cache.get("test_key");
        assertEquals("test_value", value);
    }

    @Test
    public void testGetNotExist() {
        String value = cache.get("non_existent_key_xxx");
        assertNull(value);
    }

    @Test
    public void testClear() {
        cache.put("key1", "value1");
        cache.clear();
        String value = cache.get("key1");
        assertNull(value);
    }
}

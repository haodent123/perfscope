package com.yisu.server.service;

import com.yisu.server.entity.SitePageBlock;
import com.yisu.server.mapper.SitePageBlockMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.annotation.DirtiesContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class PageBlockServiceTest {

    @Autowired
    private SitePageBlockMapper pageBlockMapper;

    @Autowired
    private PageBlockService pageBlockService;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCache() {
        if (cacheManager.getCache("pageBlocks") != null) {
            cacheManager.getCache("pageBlocks").clear();
        }
        pageBlockMapper.delete(null);
    }

    @Test
    void getPageBlocks_shouldReturnVisibleBlocksSorted() {
        SitePageBlock block1 = new SitePageBlock();
        block1.setPageKey("home");
        block1.setBlockKey("hero-slides");
        block1.setTitle("Hero");
        block1.setVisible(1);
        block1.setSortOrder(1);
        pageBlockMapper.insert(block1);

        SitePageBlock block2 = new SitePageBlock();
        block2.setPageKey("home");
        block2.setBlockKey("service-cards");
        block2.setTitle("Services");
        block2.setVisible(1);
        block2.setSortOrder(2);
        pageBlockMapper.insert(block2);

        SitePageBlock block3 = new SitePageBlock();
        block3.setPageKey("home");
        block3.setBlockKey("news-list");
        block3.setTitle("News");
        block3.setVisible(0);
        block3.setSortOrder(0);
        pageBlockMapper.insert(block3);

        List<SitePageBlock> blocks = pageBlockService.getPageBlocks("home");

        assertNotNull(blocks);
        assertEquals(2, blocks.size());
        assertEquals("hero-slides", blocks.get(0).getBlockKey());
        assertEquals("service-cards", blocks.get(1).getBlockKey());
    }

    @Test
    void getPageBlocks_shouldReturnEmptyForUnknownPage() {
        List<SitePageBlock> blocks = pageBlockService.getPageBlocks("unknown");
        assertTrue(blocks.isEmpty());
    }

    @Test
    void getPageBlocks_shouldExcludeDeletedBlocks() {
        SitePageBlock block = new SitePageBlock();
        block.setPageKey("home");
        block.setBlockKey("hero-slides");
        block.setTitle("Hero");
        block.setVisible(1);
        block.setSortOrder(1);
        pageBlockMapper.insert(block);

        pageBlockMapper.deleteById(block.getId());

        List<SitePageBlock> blocks = pageBlockService.getPageBlocks("home");
        assertTrue(blocks.isEmpty());
    }
}

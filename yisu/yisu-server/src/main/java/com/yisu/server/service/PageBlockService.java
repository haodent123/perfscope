package com.yisu.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yisu.server.entity.SitePageBlock;
import com.yisu.server.mapper.SitePageBlockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PageBlockService {

    @Autowired
    private SitePageBlockMapper pageBlockMapper;

    @Cacheable(value = "pageBlocks", key = "#pageKey")
    public List<SitePageBlock> getPageBlocks(String pageKey) {
        return pageBlockMapper.selectList(
                new QueryWrapper<SitePageBlock>()
                        .eq("page_key", pageKey)
                        .eq("visible", 1)
                        .orderByAsc("sort_order")
        );
    }
}

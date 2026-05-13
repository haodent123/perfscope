package com.yisu.server.controller;

import com.yisu.server.entity.SitePageBlock;
import com.yisu.server.service.PageBlockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/config/page")
@CrossOrigin(origins = "*")
public class PageController {

    @Autowired
    private PageBlockService pageBlockService;

    @GetMapping("/{pageKey}")
    public List<SitePageBlock> getPageBlocks(@PathVariable String pageKey) {
        return pageBlockService.getPageBlocks(pageKey);
    }
}

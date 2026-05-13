package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightCollectionConfig;
import org.jeecg.modules.freight.service.IFreightCollectionService;
import org.jeecg.modules.freight.service.impl.FreightCollectionConfigServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.shiro.authz.annotation.RequiresPermissions;

import java.util.Arrays;

@Slf4j
@RestController
@RequestMapping("/freight/collectionConfig")
public class FreightCollectionConfigController extends JeecgController<FreightCollectionConfig, FreightCollectionConfigServiceImpl> {

    @Autowired
    private IFreightCollectionService collectionService;

    @AutoLog(value = "采集配置-手动触发采集")
    @RequiresPermissions("freight:collection_config:trigger")
    @GetMapping(value = "/trigger/{indexName}")
    public Result<String> triggerCollection(@PathVariable String indexName) {
        return collectionService.triggerCollection(indexName);
    }

    @AutoLog(value = "采集配置-分页列表查询")
    @RequiresPermissions("freight:collection_config:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightCollectionConfig freightCollectionConfig,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightCollectionConfig> queryWrapper = QueryGenerator.initQueryWrapper(freightCollectionConfig, req.getParameterMap());
        Page<FreightCollectionConfig> page = new Page<>(pageNo, pageSize);
        IPage<FreightCollectionConfig> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "采集配置-添加")
    @RequiresPermissions("freight:collection_config:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightCollectionConfig freightCollectionConfig) {
        this.service.save(freightCollectionConfig);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "采集配置-编辑")
    @RequiresPermissions("freight:collection_config:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightCollectionConfig freightCollectionConfig) {
        this.service.updateById(freightCollectionConfig);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "采集配置-通过id删除")
    @RequiresPermissions("freight:collection_config:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "采集配置-批量删除")
    @RequiresPermissions("freight:collection_config:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "采集配置-导出")
    @RequiresPermissions("freight:collection_config:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightCollectionConfig freightCollectionConfig) {
        return super.exportXls(request, freightCollectionConfig, FreightCollectionConfig.class, "采集配置");
    }

    @AutoLog(value = "采集配置-导入")
    @RequiresPermissions("freight:collection_config:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightCollectionConfig.class);
    }
}

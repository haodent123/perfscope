package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.service.impl.FreightIndexServiceImpl;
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
@RequestMapping("/freight/index")
public class FreightIndexController extends JeecgController<FreightIndex, FreightIndexServiceImpl> {

    @AutoLog(value = "运价指数-分页列表查询")
    @RequiresPermissions("freight:index:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightIndex freightIndex,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightIndex> queryWrapper = QueryGenerator.initQueryWrapper(freightIndex, req.getParameterMap());
        Page<FreightIndex> page = new Page<>(pageNo, pageSize);
        IPage<FreightIndex> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "运价指数-添加")
    @RequiresPermissions("freight:index:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightIndex freightIndex) {
        this.service.save(freightIndex);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "运价指数-编辑")
    @RequiresPermissions("freight:index:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightIndex freightIndex) {
        this.service.updateById(freightIndex);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "运价指数-通过id删除")
    @RequiresPermissions("freight:index:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "运价指数-批量删除")
    @RequiresPermissions("freight:index:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "运价指数-导出")
    @RequiresPermissions("freight:index:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightIndex freightIndex) {
        return super.exportXls(request, freightIndex, FreightIndex.class, "运价指数");
    }

    @AutoLog(value = "运价指数-导入")
    @RequiresPermissions("freight:index:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightIndex.class);
    }
}

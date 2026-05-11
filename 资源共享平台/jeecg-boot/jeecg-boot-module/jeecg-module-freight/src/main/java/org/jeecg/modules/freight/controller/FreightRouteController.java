package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightRoute;
import org.jeecg.modules.freight.service.impl.FreightRouteServiceImpl;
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
@RequestMapping("/freight/route")
public class FreightRouteController extends JeecgController<FreightRoute, FreightRouteServiceImpl> {

    @AutoLog(value = "航线信息-分页列表查询")
    @RequiresPermissions("freight:route:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightRoute freightRoute,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightRoute> queryWrapper = QueryGenerator.initQueryWrapper(freightRoute, req.getParameterMap());
        Page<FreightRoute> page = new Page<>(pageNo, pageSize);
        IPage<FreightRoute> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "航线信息-添加")
    @RequiresPermissions("freight:route:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightRoute freightRoute) {
        this.service.save(freightRoute);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "航线信息-编辑")
    @RequiresPermissions("freight:route:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightRoute freightRoute) {
        this.service.updateById(freightRoute);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "航线信息-通过id删除")
    @RequiresPermissions("freight:route:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "航线信息-批量删除")
    @RequiresPermissions("freight:route:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "航线信息-导出")
    @RequiresPermissions("freight:route:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightRoute freightRoute) {
        return super.exportXls(request, freightRoute, FreightRoute.class, "航线信息");
    }

    @AutoLog(value = "航线信息-导入")
    @RequiresPermissions("freight:route:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightRoute.class);
    }
}

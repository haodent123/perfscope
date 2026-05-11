package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightPort;
import org.jeecg.modules.freight.service.impl.FreightPortServiceImpl;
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
@RequestMapping("/freight/port")
public class FreightPortController extends JeecgController<FreightPort, FreightPortServiceImpl> {

    @AutoLog(value = "港口信息-分页列表查询")
    @RequiresPermissions("freight:port:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightPort freightPort,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightPort> queryWrapper = QueryGenerator.initQueryWrapper(freightPort, req.getParameterMap());
        Page<FreightPort> page = new Page<>(pageNo, pageSize);
        IPage<FreightPort> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "港口信息-添加")
    @RequiresPermissions("freight:port:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightPort freightPort) {
        this.service.save(freightPort);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "港口信息-编辑")
    @RequiresPermissions("freight:port:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightPort freightPort) {
        this.service.updateById(freightPort);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "港口信息-通过id删除")
    @RequiresPermissions("freight:port:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "港口信息-批量删除")
    @RequiresPermissions("freight:port:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "港口信息-导出")
    @RequiresPermissions("freight:port:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightPort freightPort) {
        return super.exportXls(request, freightPort, FreightPort.class, "港口信息");
    }

    @AutoLog(value = "港口信息-导入")
    @RequiresPermissions("freight:port:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightPort.class);
    }
}

package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightImportLog;
import org.jeecg.modules.freight.service.impl.FreightImportLogServiceImpl;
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
@RequestMapping("/freight/importLog")
public class FreightImportLogController extends JeecgController<FreightImportLog, FreightImportLogServiceImpl> {

    @AutoLog(value = "导入日志-分页列表查询")
    @RequiresPermissions("freight:import_log:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightImportLog freightImportLog,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightImportLog> queryWrapper = QueryGenerator.initQueryWrapper(freightImportLog, req.getParameterMap());
        Page<FreightImportLog> page = new Page<>(pageNo, pageSize);
        IPage<FreightImportLog> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "导入日志-添加")
    @RequiresPermissions("freight:import_log:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightImportLog freightImportLog) {
        this.service.save(freightImportLog);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "导入日志-编辑")
    @RequiresPermissions("freight:import_log:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightImportLog freightImportLog) {
        this.service.updateById(freightImportLog);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "导入日志-通过id删除")
    @RequiresPermissions("freight:import_log:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "导入日志-批量删除")
    @RequiresPermissions("freight:import_log:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "导入日志-导出")
    @RequiresPermissions("freight:import_log:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightImportLog freightImportLog) {
        return super.exportXls(request, freightImportLog, FreightImportLog.class, "导入日志");
    }

    @AutoLog(value = "导入日志-导入")
    @RequiresPermissions("freight:import_log:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightImportLog.class);
    }
}

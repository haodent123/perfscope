package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightCustomer;
import org.jeecg.modules.freight.service.impl.FreightCustomerServiceImpl;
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
@RequestMapping("/freight/customer")
public class FreightCustomerController extends JeecgController<FreightCustomer, FreightCustomerServiceImpl> {

    @AutoLog(value = "客户信息-分页列表查询")
    @RequiresPermissions("freight:customer:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightCustomer freightCustomer,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightCustomer> queryWrapper = QueryGenerator.initQueryWrapper(freightCustomer, req.getParameterMap());
        Page<FreightCustomer> page = new Page<>(pageNo, pageSize);
        IPage<FreightCustomer> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "客户信息-添加")
    @RequiresPermissions("freight:customer:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightCustomer freightCustomer) {
        this.service.save(freightCustomer);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "客户信息-编辑")
    @RequiresPermissions("freight:customer:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightCustomer freightCustomer) {
        this.service.updateById(freightCustomer);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "客户信息-通过id删除")
    @RequiresPermissions("freight:customer:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "客户信息-批量删除")
    @RequiresPermissions("freight:customer:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "客户信息-导出")
    @RequiresPermissions("freight:customer:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightCustomer freightCustomer) {
        return super.exportXls(request, freightCustomer, FreightCustomer.class, "客户信息");
    }

    @AutoLog(value = "客户信息-导入")
    @RequiresPermissions("freight:customer:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightCustomer.class);
    }
}

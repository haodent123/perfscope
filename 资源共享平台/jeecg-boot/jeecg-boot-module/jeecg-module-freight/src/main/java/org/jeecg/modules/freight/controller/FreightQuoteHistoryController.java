package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.service.IFreightImportService;
import org.jeecg.modules.freight.service.impl.FreightQuoteHistoryServiceImpl;
import org.jeecg.modules.freight.vo.FreightImportPreviewVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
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
@RequestMapping("/freight/quoteHistory")
public class FreightQuoteHistoryController extends JeecgController<FreightQuoteHistory, FreightQuoteHistoryServiceImpl> {

    @AutoLog(value = "报价历史-分页列表查询")
    @RequiresPermissions("freight:quote_history:list")
    @GetMapping(value = "/list")
    public Result<?> queryPageList(FreightQuoteHistory freightQuoteHistory,
                                   @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                   @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                   HttpServletRequest req) {
        QueryWrapper<FreightQuoteHistory> queryWrapper = QueryGenerator.initQueryWrapper(freightQuoteHistory, req.getParameterMap());
        Page<FreightQuoteHistory> page = new Page<>(pageNo, pageSize);
        IPage<FreightQuoteHistory> pageList = this.service.page(page, queryWrapper);
        return Result.ok(pageList);
    }

    @AutoLog(value = "报价历史-添加")
    @RequiresPermissions("freight:quote_history:add")
    @PostMapping(value = "/add")
    public Result<?> add(@RequestBody FreightQuoteHistory freightQuoteHistory) {
        this.service.save(freightQuoteHistory);
        return Result.ok("添加成功！");
    }

    @AutoLog(value = "报价历史-编辑")
    @RequiresPermissions("freight:quote_history:edit")
    @PutMapping(value = "/edit")
    public Result<?> edit(@RequestBody FreightQuoteHistory freightQuoteHistory) {
        this.service.updateById(freightQuoteHistory);
        return Result.ok("编辑成功！");
    }

    @AutoLog(value = "报价历史-通过id删除")
    @RequiresPermissions("freight:quote_history:delete")
    @DeleteMapping(value = "/delete")
    public Result<?> delete(@RequestParam(name = "id") String id) {
        this.service.removeById(id);
        return Result.ok("删除成功！");
    }

    @AutoLog(value = "报价历史-批量删除")
    @RequiresPermissions("freight:quote_history:deleteBatch")
    @DeleteMapping(value = "/deleteBatch")
    public Result<?> deleteBatch(@RequestParam(name = "ids") String ids) {
        this.service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.ok("批量删除成功！");
    }

    @AutoLog(value = "报价历史-导出")
    @RequiresPermissions("freight:quote_history:exportXls")
    @RequestMapping(value = "/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, FreightQuoteHistory freightQuoteHistory) {
        return super.exportXls(request, freightQuoteHistory, FreightQuoteHistory.class, "报价历史");
    }

    @AutoLog(value = "报价历史-导入")
    @RequiresPermissions("freight:quote_history:importExcel")
    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, FreightQuoteHistory.class);
    }

    @Autowired
    private IFreightImportService importService;

    @AutoLog(value = "报价历史-导入预览")
    @RequiresPermissions("freight:quote_history:importExcel")
    @PostMapping(value = "/importQuote/preview")
    public Result<FreightImportPreviewVO> importQuotePreview(@RequestParam("file") MultipartFile file) {
        FreightImportPreviewVO vo = importService.previewQuoteExcel(file);
        return Result.ok(vo);
    }

    @AutoLog(value = "报价历史-确认导入")
    @RequiresPermissions("freight:quote_history:importExcel")
    @PostMapping(value = "/importQuote/confirm")
    public Result<?> importQuoteConfirm(@RequestParam("importId") String importId) {
        return importService.confirmImportQuote(importId);
    }
}

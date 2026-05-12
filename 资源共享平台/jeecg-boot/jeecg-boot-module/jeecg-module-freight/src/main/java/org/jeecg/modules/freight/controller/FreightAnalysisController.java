package org.jeecg.modules.freight.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.entity.FreightIndex;
import org.jeecg.modules.freight.entity.FreightQuoteHistory;
import org.jeecg.modules.freight.service.IFreightAnalysisService;
import org.jeecg.modules.freight.service.impl.FreightIndexServiceImpl;
import org.jeecg.modules.freight.vo.FreightTrend3VO;
import org.jeecg.modules.freight.vo.FreightTrend4VO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.apache.shiro.authz.annotation.RequiresPermissions;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/freight/analysis")
public class FreightAnalysisController extends JeecgController<FreightIndex, FreightIndexServiceImpl> {

    @Autowired
    private IFreightAnalysisService analysisService;

    @AutoLog(value = "运价管理-三维度趋势查询")
    @GetMapping("/trend3")
    @RequiresPermissions("freight:analysis:trend3")
    public Result<List<FreightTrend3VO>> trend3(FreightIndex entity, TrendQueryDTO query, HttpServletRequest req) {
        QueryWrapper<FreightIndex> wrapper = QueryGenerator.initQueryWrapper(entity, req.getParameterMap());
        if (query.getPeriodStart() != null) {
            wrapper.ge("index_date", query.getPeriodStart());
        }
        if (query.getPeriodEnd() != null) {
            wrapper.le("index_date", query.getPeriodEnd());
        }
        List<FreightTrend3VO> list = analysisService.queryTrend3(wrapper);
        return Result.ok(list);
    }

    @AutoLog(value = "运价管理-四维度趋势查询")
    @GetMapping("/trend4")
    @RequiresPermissions("freight:analysis:trend4")
    public Result<FreightTrend4VO> trend4(FreightIndex indexEntity, FreightQuoteHistory quoteEntity,
                                           TrendQueryDTO query, HttpServletRequest req) {
        QueryWrapper<FreightIndex> indexWrapper = QueryGenerator.initQueryWrapper(indexEntity, req.getParameterMap());
        if (query.getPeriodStart() != null) {
            indexWrapper.ge("index_date", query.getPeriodStart());
        }
        if (query.getPeriodEnd() != null) {
            indexWrapper.le("index_date", query.getPeriodEnd());
        }

        QueryWrapper<FreightQuoteHistory> quoteWrapper = QueryGenerator.initQueryWrapper(quoteEntity, req.getParameterMap());

        FreightTrend4VO vo = analysisService.queryTrend4(indexWrapper, quoteWrapper, query);
        return Result.ok(vo);
    }
}

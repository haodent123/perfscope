package org.jeecg.modules.freight.controller;

import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.freight.dto.TrendQueryDTO;
import org.jeecg.modules.freight.service.IFreightAnalysisService;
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
public class FreightAnalysisController {

    @Autowired
    private IFreightAnalysisService analysisService;

    @AutoLog(value = "运价管理-三维度趋势查询")
    @GetMapping("/trend3")
    @RequiresPermissions("freight:analysis:trend3")
    public Result<List<FreightTrend3VO>> trend3(TrendQueryDTO query) {
        List<FreightTrend3VO> list = analysisService.queryTrend3(query);
        return Result.OK(list);
    }

    @AutoLog(value = "运价管理-四维度趋势查询")
    @GetMapping("/trend4")
    @RequiresPermissions("freight:analysis:trend4")
    public Result<FreightTrend4VO> trend4(TrendQueryDTO query) {
        FreightTrend4VO vo = analysisService.queryTrend4(query);
        return Result.OK(vo);
    }
}

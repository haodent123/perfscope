package org.jeecg.modules.freight.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.jeecg.modules.freight.service.impl.FreightIndexRouteMappingServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/freight/indexRouteMapping")
public class FreightIndexRouteMappingController extends JeecgController<FreightIndexRouteMapping, FreightIndexRouteMappingServiceImpl> {

    @Autowired
    private IFreightIndexRouteMappingService routeMappingService;

    @AutoLog(value = "航线映射-查询出口区域列表")
    @GetMapping("/areaToList")
    public Result<List<String>> areaToList() {
        List<String> list = routeMappingService.selectDistinctAreaTo();
        return Result.ok(list);
    }

    @AutoLog(value = "航线映射-根据出口区域查询航线列表")
    @GetMapping("/listByAreaTo")
    public Result<List<FreightIndexRouteMapping>> listByAreaTo(@RequestParam String areaTo) {
        List<FreightIndexRouteMapping> list = routeMappingService.list(
            new QueryWrapper<FreightIndexRouteMapping>()
                .eq("area_to", areaTo)
                .orderByAsc("index_name", "index_route_code")
        );
        return Result.ok(list);
    }
}

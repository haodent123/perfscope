package org.jeecg.modules.freight.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

import java.util.List;

public interface IFreightIndexRouteMappingService extends IService<FreightIndexRouteMapping> {

    FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode);

    FreightIndexRouteMapping getByIndexAndRouteName(String indexName, String indexRouteName);

    List<String> selectDistinctAreaTo();
}

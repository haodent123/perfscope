package org.jeecg.modules.freight.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

public interface IFreightIndexRouteMappingService extends IService<FreightIndexRouteMapping> {

    FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode);
}

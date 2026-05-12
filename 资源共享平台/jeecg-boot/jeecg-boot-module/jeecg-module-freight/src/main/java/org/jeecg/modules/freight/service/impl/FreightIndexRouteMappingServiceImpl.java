package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.mapper.FreightIndexRouteMappingMapper;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.springframework.stereotype.Service;

@Service
public class FreightIndexRouteMappingServiceImpl
    extends ServiceImpl<FreightIndexRouteMappingMapper, FreightIndexRouteMapping>
    implements IFreightIndexRouteMappingService {

    @Override
    public FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode) {
        return baseMapper.selectByIndexAndCode(indexName, indexRouteCode);
    }
}

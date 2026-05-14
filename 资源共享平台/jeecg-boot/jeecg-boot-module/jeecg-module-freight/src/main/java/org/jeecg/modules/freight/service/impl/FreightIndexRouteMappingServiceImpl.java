package org.jeecg.modules.freight.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;
import org.jeecg.modules.freight.mapper.FreightIndexRouteMappingMapper;
import org.jeecg.modules.freight.service.IFreightIndexRouteMappingService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class FreightIndexRouteMappingServiceImpl
    extends ServiceImpl<FreightIndexRouteMappingMapper, FreightIndexRouteMapping>
    implements IFreightIndexRouteMappingService {

    @Override
    public FreightIndexRouteMapping getByIndexAndCode(String indexName, String indexRouteCode) {
        return baseMapper.selectByIndexAndCode(indexName, indexRouteCode);
    }

    @Override
    public FreightIndexRouteMapping getByIndexAndRouteName(String indexName, String indexRouteName) {
        return baseMapper.selectByIndexAndRouteName(indexName, indexRouteName);
    }

    @Override
    public List<String> selectDistinctAreaTo() {
        return baseMapper.selectObjs(
            new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<FreightIndexRouteMapping>()
                .select("DISTINCT area_to")
                .isNotNull("area_to")
                .orderByAsc("area_to")
        ).stream()
         .map(Object::toString)
         .collect(Collectors.toList());
    }
}

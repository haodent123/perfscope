package org.jeecg.modules.freight.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.freight.entity.FreightIndexRouteMapping;

public interface FreightIndexRouteMappingMapper extends BaseMapper<FreightIndexRouteMapping> {

    FreightIndexRouteMapping selectByIndexAndCode(@Param("indexName") String indexName,
                                                   @Param("indexRouteCode") String indexRouteCode);
}

package org.jeecg.modules.freight.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.freight.entity.FreightCollectionConfig;

import java.util.List;

public interface FreightCollectionConfigMapper extends BaseMapper<FreightCollectionConfig> {

    @Select("SELECT * FROM freight_collection_config WHERE enabled = 1")
    List<FreightCollectionConfig> selectEnabled();

    @Select("SELECT * FROM freight_collection_config WHERE index_name = #{indexName} LIMIT 1")
    FreightCollectionConfig selectByIndexName(String indexName);
}

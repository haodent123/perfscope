package org.jeecg.modules.freight.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.freight.entity.FreightIndex;

import java.util.Date;

public interface FreightIndexMapper extends BaseMapper<FreightIndex> {

    @Select("SELECT COUNT(1) FROM freight_index WHERE index_name = #{indexName} AND index_code = #{indexCode} AND index_date = #{indexDate}")
    int existsByIndexAndDate(@Param("indexName") String indexName,
                             @Param("indexCode") String indexCode,
                             @Param("indexDate") Date indexDate);
}

package com.perfscope.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.perfscope.server.entity.InterfaceStatsHourly;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface InterfaceStatsHourlyMapper extends BaseMapper<InterfaceStatsHourly> {

    @Update("DELETE FROM interface_stats_hourly WHERE stat_date < DATE(#{cutoff})")
    int deleteBefore(@Param("cutoff") LocalDateTime cutoff);
}

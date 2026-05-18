package com.perfscope.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.perfscope.server.entity.SlowRequestLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface SlowRequestLogMapper extends BaseMapper<SlowRequestLog> {

    @Update("DELETE FROM slow_request_log WHERE created_at < #{cutoff}")
    int deleteBefore(@Param("cutoff") LocalDateTime cutoff);
}

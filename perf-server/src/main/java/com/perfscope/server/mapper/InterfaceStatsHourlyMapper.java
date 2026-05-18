package com.perfscope.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.perfscope.server.entity.InterfaceStatsHourly;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface InterfaceStatsHourlyMapper extends BaseMapper<InterfaceStatsHourly> {

    @Update("""
        INSERT INTO interface_stats_hourly
            (project_id, interface_path, http_method, stat_date, stat_hour, total_count, slow_count,
             error_count, avg_ms, max_ms, p95_ms, p99_ms)
        VALUES
            (#{projectId}, #{interfacePath}, #{httpMethod}, #{statDate}, #{statHour}, #{totalCount}, #{slowCount},
             #{errorCount}, #{avgMs}, #{maxMs}, #{p95Ms}, #{p99Ms})
        ON DUPLICATE KEY UPDATE
            total_count = total_count + VALUES(total_count),
            slow_count = slow_count + VALUES(slow_count),
            error_count = error_count + VALUES(error_count),
            avg_ms = (@old_total := total_count, @old_avg := avg_ms,
                      (@old_total * @old_avg + VALUES(total_count) * VALUES(avg_ms))
                      / (@old_total + VALUES(total_count))),
            max_ms = GREATEST(max_ms, VALUES(max_ms)),
            updated_at = NOW()
        """)
    int upsert(@Param("projectId") String projectId,
               @Param("interfacePath") String interfacePath,
               @Param("httpMethod") String httpMethod,
               @Param("statDate") java.time.LocalDate statDate,
               @Param("statHour") Integer statHour,
               @Param("totalCount") Long totalCount,
               @Param("slowCount") Long slowCount,
               @Param("errorCount") Long errorCount,
               @Param("avgMs") Double avgMs,
               @Param("maxMs") Long maxMs,
               @Param("p95Ms") Long p95Ms,
               @Param("p99Ms") Long p99Ms);

    @Update("DELETE FROM interface_stats_hourly WHERE stat_date < DATE(#{cutoff})")
    int deleteBefore(@Param("cutoff") LocalDateTime cutoff);
}

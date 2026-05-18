package com.perfscope.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.perfscope.server.entity.InterfaceStatsMinute;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface InterfaceStatsMinuteMapper extends BaseMapper<InterfaceStatsMinute> {

    @Update("""
        INSERT INTO interface_stats_minute
            (project_id, interface_path, http_method, stat_time, total_count, slow_count,
             error_count, avg_ms, max_ms, min_ms, p50_ms, p95_ms, p99_ms)
        VALUES
            (#{projectId}, #{interfacePath}, #{httpMethod}, #{statTime}, #{totalCount}, #{slowCount},
             #{errorCount}, #{avgMs}, #{maxMs}, #{minMs}, #{p50Ms}, #{p95Ms}, #{p99Ms})
        ON DUPLICATE KEY UPDATE
            total_count = total_count + VALUES(total_count),
            slow_count = slow_count + VALUES(slow_count),
            error_count = error_count + VALUES(error_count),
            avg_ms = (@old_total := total_count, @old_avg := avg_ms,
                      (@old_total * @old_avg + VALUES(total_count) * VALUES(avg_ms))
                      / (@old_total + VALUES(total_count))),
            max_ms = GREATEST(max_ms, VALUES(max_ms)),
            min_ms = LEAST(min_ms, VALUES(min_ms)),
            updated_at = NOW()
        """)
    int upsert(@Param("projectId") String projectId,
               @Param("interfacePath") String interfacePath,
               @Param("httpMethod") String httpMethod,
               @Param("statTime") LocalDateTime statTime,
               @Param("totalCount") Long totalCount,
               @Param("slowCount") Long slowCount,
               @Param("errorCount") Long errorCount,
               @Param("avgMs") Double avgMs,
               @Param("maxMs") Long maxMs,
               @Param("minMs") Long minMs,
               @Param("p50Ms") Long p50Ms,
               @Param("p95Ms") Long p95Ms,
               @Param("p99Ms") Long p99Ms);

    @Update("DELETE FROM interface_stats_minute WHERE stat_time < #{cutoff}")
    int deleteBefore(@Param("cutoff") LocalDateTime cutoff);
}

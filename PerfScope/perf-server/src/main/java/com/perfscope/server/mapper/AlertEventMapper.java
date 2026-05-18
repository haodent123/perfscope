package com.perfscope.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.perfscope.server.entity.AlertEvent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AlertEventMapper extends BaseMapper<AlertEvent> {

    @Select("SELECT * FROM alert_event WHERE status IN ('FIRING', 'ACKNOWLEDGED') ORDER BY created_at DESC")
    List<AlertEvent> selectActiveAlerts();

    @Select("SELECT * FROM alert_event WHERE rule_id = #{ruleId} AND status IN ('FIRING', 'ACKNOWLEDGED') ORDER BY created_at DESC LIMIT 1")
    AlertEvent selectLatestActiveByRule(@Param("ruleId") Long ruleId);

    @Update("UPDATE alert_event SET status = 'ACKNOWLEDGED', acknowledged_at = NOW(), acknowledged_by = #{user} WHERE id = #{id} AND status = 'FIRING'")
    int acknowledge(@Param("id") Long id, @Param("user") String user);

    @Update("UPDATE alert_event SET status = 'RESOLVED', resolved_at = NOW(), resolved_reason = #{reason} WHERE id = #{id} AND status IN ('FIRING', 'ACKNOWLEDGED')")
    int resolve(@Param("id") Long id, @Param("reason") String reason);

    @Update("UPDATE alert_event SET status = 'SILENCED' WHERE id = #{id} AND status IN ('FIRING', 'ACKNOWLEDGED')")
    int silence(@Param("id") Long id);

    @Update("UPDATE alert_event SET status = 'CLOSED', closed_at = NOW() WHERE id = #{id}")
    int close(@Param("id") Long id);
}

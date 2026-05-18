package com.perfscope.server.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.perfscope.server.entity.AlertRule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AlertRuleMapper extends BaseMapper<AlertRule> {

    @Select("SELECT * FROM alert_rule WHERE enabled = 1")
    List<AlertRule> selectAllEnabled();

    @Select("SELECT * FROM alert_rule WHERE project_id = #{projectId} AND enabled = 1")
    List<AlertRule> selectByProjectId(@Param("projectId") String projectId);
}

package com.perfscope.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.perfscope.server.entity.AlertRule;
import com.perfscope.server.mapper.AlertRuleMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AlertRuleService {

    private final AlertRuleMapper alertRuleMapper;

    public AlertRuleService(AlertRuleMapper alertRuleMapper) {
        this.alertRuleMapper = alertRuleMapper;
    }

    public AlertRule create(AlertRule rule) {
        alertRuleMapper.insert(rule);
        return rule;
    }

    public AlertRule update(Long id, AlertRule rule) {
        rule.setId(id);
        alertRuleMapper.updateById(rule);
        return alertRuleMapper.selectById(id);
    }

    public AlertRule getById(Long id) {
        return alertRuleMapper.selectById(id);
    }

    public List<AlertRule> listByProject(String projectId) {
        return alertRuleMapper.selectByProjectId(projectId);
    }

    public List<AlertRule> listAll() {
        return alertRuleMapper.selectList(new QueryWrapper<AlertRule>().orderByDesc("updated_at"));
    }

    public void delete(Long id) {
        alertRuleMapper.deleteById(id);
    }

    public void toggleEnabled(Long id, boolean enabled) {
        AlertRule rule = alertRuleMapper.selectById(id);
        if (rule != null) {
            rule.setEnabled(enabled ? 1 : 0);
            alertRuleMapper.updateById(rule);
        }
    }
}

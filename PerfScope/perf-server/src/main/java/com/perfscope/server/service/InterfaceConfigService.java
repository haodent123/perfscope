package com.perfscope.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.perfscope.server.entity.InterfaceConfig;
import com.perfscope.server.entity.ProjectConfig;
import com.perfscope.server.mapper.InterfaceConfigMapper;
import com.perfscope.server.mapper.ProjectConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InterfaceConfigService {

    private final InterfaceConfigMapper interfaceConfigMapper;
    private final ProjectConfigMapper projectConfigMapper;

    public InterfaceConfigService(InterfaceConfigMapper interfaceConfigMapper,
                                  ProjectConfigMapper projectConfigMapper) {
        this.interfaceConfigMapper = interfaceConfigMapper;
        this.projectConfigMapper = projectConfigMapper;
    }

    // --- Project Config ---

    public ProjectConfig createProject(ProjectConfig config) {
        projectConfigMapper.insert(config);
        return config;
    }

    public ProjectConfig updateProject(String projectId, ProjectConfig config) {
        ProjectConfig existing = projectConfigMapper.selectOne(
                new QueryWrapper<ProjectConfig>().eq("project_id", projectId));
        if (existing == null) {
            throw new IllegalArgumentException("Project not found: " + projectId);
        }
        config.setId(existing.getId());
        projectConfigMapper.updateById(config);
        return projectConfigMapper.selectById(existing.getId());
    }

    public ProjectConfig getProject(String projectId) {
        return projectConfigMapper.selectOne(
                new QueryWrapper<ProjectConfig>().eq("project_id", projectId));
    }

    public List<ProjectConfig> listProjects() {
        return projectConfigMapper.selectList(new QueryWrapper<ProjectConfig>().orderByDesc("updated_at"));
    }

    public void deleteProject(String projectId) {
        projectConfigMapper.delete(new QueryWrapper<ProjectConfig>().eq("project_id", projectId));
    }

    // --- Interface Config ---

    public InterfaceConfig getInterfaceConfig(Long id) {
        return interfaceConfigMapper.selectById(id);
    }

    public List<InterfaceConfig> listByProject(String projectId) {
        return interfaceConfigMapper.selectList(
                new QueryWrapper<InterfaceConfig>()
                        .eq("project_id", projectId)
                        .orderByDesc("updated_at"));
    }

    public InterfaceConfig updateThreshold(Long id, Long thresholdMs, Long stacktraceThresholdMs) {
        InterfaceConfig config = interfaceConfigMapper.selectById(id);
        if (config == null) {
            throw new IllegalArgumentException("Interface config not found: " + id);
        }
        if (thresholdMs != null) {
            config.setThresholdMs(thresholdMs);
        }
        if (stacktraceThresholdMs != null) {
            config.setStacktraceThresholdMs(stacktraceThresholdMs);
        }
        interfaceConfigMapper.updateById(config);
        return config;
    }

    public InterfaceConfig updateSamplingRate(Long id, Double samplingRate) {
        InterfaceConfig config = interfaceConfigMapper.selectById(id);
        if (config == null) {
            throw new IllegalArgumentException("Interface config not found: " + id);
        }
        if (samplingRate != null) {
            config.setSamplingRate(Math.max(0.0, Math.min(1.0, samplingRate)));
        }
        interfaceConfigMapper.updateById(config);
        return config;
    }

    public InterfaceConfig toggleAlert(Long id, boolean enabled) {
        InterfaceConfig config = interfaceConfigMapper.selectById(id);
        if (config == null) {
            throw new IllegalArgumentException("Interface config not found: " + id);
        }
        config.setAlertEnabled(enabled ? 1 : 0);
        interfaceConfigMapper.updateById(config);
        return config;
    }

    @Transactional
    public int batchUpdateThreshold(String projectId, Long thresholdMs) {
        if (thresholdMs == null || thresholdMs <= 0) {
            throw new IllegalArgumentException("thresholdMs must be positive");
        }
        InterfaceConfig update = new InterfaceConfig();
        update.setThresholdMs(thresholdMs);
        return interfaceConfigMapper.update(update,
                new QueryWrapper<InterfaceConfig>().eq("project_id", projectId));
    }
}

package com.perfscope.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.perfscope.server.entity.SlowRequestLog;
import com.perfscope.server.mapper.SlowRequestLogMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TraceService {

    private final SlowRequestLogMapper slowRequestLogMapper;
    private final SlowRequestEsService slowRequestEsService;

    public TraceService(SlowRequestLogMapper slowRequestLogMapper,
                        SlowRequestEsService slowRequestEsService) {
        this.slowRequestLogMapper = slowRequestLogMapper;
        this.slowRequestEsService = slowRequestEsService;
    }

    public SlowRequestLog getTrace(String traceId) {
        // Try ES first
        List<SlowRequestLog> esResults = slowRequestEsService.searchByTraceId(traceId);
        if (!esResults.isEmpty()) {
            return esResults.get(0);
        }
        // Fallback to MySQL
        List<SlowRequestLog> list = slowRequestLogMapper.selectList(
                new QueryWrapper<SlowRequestLog>()
                        .eq("trace_id", traceId)
                        .orderByDesc("created_at")
                        .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<SlowRequestLog> listByInterface(String projectId, String interfacePath,
                                                 int page, int size) {
        // Try ES first for fast full-text search
        List<SlowRequestLog> esResults = slowRequestEsService.searchByInterface(
                projectId, interfacePath, page * size + size);
        if (!esResults.isEmpty()) {
            int from = (page - 1) * size;
            int to = Math.min(from + size, esResults.size());
            if (from < esResults.size() && from < to) {
                return esResults.subList(from, to);
            }
        }
        // Fallback to MySQL
        Page<SlowRequestLog> pg = new Page<>(page, size);
        slowRequestLogMapper.selectPage(pg,
                new QueryWrapper<SlowRequestLog>()
                        .eq("project_id", projectId)
                        .eq("interface_path", interfacePath)
                        .orderByDesc("created_at"));
        return pg.getRecords();
    }
}

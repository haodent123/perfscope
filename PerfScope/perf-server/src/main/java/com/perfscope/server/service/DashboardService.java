package com.perfscope.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.perfscope.server.entity.InterfaceStatsMinute;
import com.perfscope.server.entity.SlowRequestLog;
import com.perfscope.server.mapper.InterfaceStatsMinuteMapper;
import com.perfscope.server.mapper.SlowRequestLogMapper;
import com.perfscope.server.model.OverviewDto;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final InterfaceStatsMinuteMapper statsMapper;
    private final SlowRequestLogMapper slowRequestLogMapper;

    public DashboardService(InterfaceStatsMinuteMapper statsMapper,
                            SlowRequestLogMapper slowRequestLogMapper) {
        this.statsMapper = statsMapper;
        this.slowRequestLogMapper = slowRequestLogMapper;
    }

    public OverviewDto getOverview(String projectId, String range) {
        LocalDateTime end = LocalDateTime.now();
        LocalDateTime start = parseRange(end, range);

        List<InterfaceStatsMinute> stats = statsMapper.selectList(
                new QueryWrapper<InterfaceStatsMinute>()
                        .eq("project_id", projectId)
                        .ge("stat_time", start)
                        .le("stat_time", end)
                        .orderByAsc("stat_time"));

        OverviewDto dto = new OverviewDto();
        dto.setProjectId(projectId);
        dto.setRange(range);
        dto.setSummary(buildSummary(stats));
        dto.setTrend5Min(buildTrend(stats));
        dto.setTopSlowInterfaces(buildTopSlow(stats));
        return dto;
    }

    private OverviewDto.Summary buildSummary(List<InterfaceStatsMinute> stats) {
        OverviewDto.Summary s = new OverviewDto.Summary();
        if (stats.isEmpty()) return s;

        long total = stats.stream().mapToLong(InterfaceStatsMinute::getTotalCount).sum();
        long slow = stats.stream().mapToLong(InterfaceStatsMinute::getSlowCount).sum();
        double avg = stats.stream().mapToDouble(InterfaceStatsMinute::getAvgMs).average().orElse(0);
        long p95 = stats.stream().mapToLong(InterfaceStatsMinute::getP95Ms).max().orElse(0);
        long p99 = stats.stream().mapToLong(InterfaceStatsMinute::getP99Ms).max().orElse(0);

        s.setTotalRequests(total);
        s.setSlowCount(slow);
        s.setSlowRate(total > 0 ? (double) slow / total * 100 : 0);
        s.setAvgDurationMs(avg);
        s.setP95DurationMs(p95);
        s.setP99DurationMs(p99);
        return s;
    }

    private List<OverviewDto.TrendPoint> buildTrend(List<InterfaceStatsMinute> stats) {
        Map<LocalDateTime, List<InterfaceStatsMinute>> grouped = stats.stream()
                .collect(Collectors.groupingBy(InterfaceStatsMinute::getStatTime));

        List<OverviewDto.TrendPoint> trend = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    List<InterfaceStatsMinute> list = entry.getValue();
                    OverviewDto.TrendPoint p = new OverviewDto.TrendPoint();
                    p.setTimestamp(entry.getKey().format(fmt));
                    p.setTotalCount(list.stream().mapToLong(InterfaceStatsMinute::getTotalCount).sum());
                    p.setSlowCount(list.stream().mapToLong(InterfaceStatsMinute::getSlowCount).sum());
                    p.setAvgMs(list.stream().mapToDouble(InterfaceStatsMinute::getAvgMs).average().orElse(0));
                    p.setP95Ms(list.stream().mapToLong(InterfaceStatsMinute::getP95Ms).max().orElse(0));
                    p.setP99Ms(list.stream().mapToLong(InterfaceStatsMinute::getP99Ms).max().orElse(0));
                    trend.add(p);
                });
        return trend;
    }

    private List<OverviewDto.TopInterface> buildTopSlow(List<InterfaceStatsMinute> stats) {
        Map<String, List<InterfaceStatsMinute>> grouped = stats.stream()
                .collect(Collectors.groupingBy(s -> s.getInterfacePath() + "#" + s.getHttpMethod()));

        List<OverviewDto.TopInterface> result = new ArrayList<>();
        grouped.forEach((key, list) -> {
            long total = list.stream().mapToLong(InterfaceStatsMinute::getTotalCount).sum();
            long slow = list.stream().mapToLong(InterfaceStatsMinute::getSlowCount).sum();
            if (slow == 0) return;

            OverviewDto.TopInterface ti = new OverviewDto.TopInterface();
            String[] parts = key.split("#", 2);
            ti.setInterfacePath(parts[0]);
            ti.setHttpMethod(parts.length > 1 ? parts[1] : "GET");
            ti.setSlowCount(slow);
            ti.setSlowRate(total > 0 ? (double) slow / total * 100 : 0);
            ti.setAvgMs(list.stream().mapToDouble(InterfaceStatsMinute::getAvgMs).average().orElse(0));
            ti.setP95Ms(list.stream().mapToLong(InterfaceStatsMinute::getP95Ms).max().orElse(0));
            result.add(ti);
        });

        result.sort(Comparator.comparingLong(OverviewDto.TopInterface::getSlowCount).reversed());
        return result.stream().limit(10).toList();
    }

    private LocalDateTime parseRange(LocalDateTime end, String range) {
        return switch (range) {
            case "1h" -> end.minus(1, ChronoUnit.HOURS);
            case "6h" -> end.minus(6, ChronoUnit.HOURS);
            case "1d", "24h" -> end.minus(24, ChronoUnit.HOURS);
            case "7d" -> end.minus(7, ChronoUnit.DAYS);
            case "30d" -> end.minus(30, ChronoUnit.DAYS);
            default -> end.minus(24, ChronoUnit.HOURS);
        };
    }
}

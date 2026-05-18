package com.perfscope.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.perfscope.server.entity.InterfaceStatsMinute;
import com.perfscope.server.mapper.InterfaceStatsMinuteMapper;
import com.perfscope.server.model.InterfaceStatsDto;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InterfaceService {

    private final InterfaceStatsMinuteMapper statsMapper;

    public InterfaceService(InterfaceStatsMinuteMapper statsMapper) {
        this.statsMapper = statsMapper;
    }

    public List<InterfaceStatsDto> listInterfaces(String projectId, String search,
                                                   String sort, String order,
                                                   int page, int size) {
        LocalDateTime end = LocalDateTime.now();
        LocalDateTime start = end.minus(24, ChronoUnit.HOURS);

        QueryWrapper<InterfaceStatsMinute> qw = new QueryWrapper<>();
        qw.eq("project_id", projectId)
          .ge("stat_time", start)
          .le("stat_time", end);
        if (search != null && !search.isBlank()) {
            qw.like("interface_path", search);
        }

        List<InterfaceStatsMinute> stats = statsMapper.selectList(qw);

        Map<String, List<InterfaceStatsMinute>> grouped = stats.stream()
                .collect(Collectors.groupingBy(s -> s.getInterfacePath() + "#" + s.getHttpMethod()));

        List<InterfaceStatsDto> result = new ArrayList<>();
        grouped.forEach((key, list) -> {
            long total = list.stream().mapToLong(InterfaceStatsMinute::getTotalCount).sum();
            long slow = list.stream().mapToLong(InterfaceStatsMinute::getSlowCount).sum();
            long error = list.stream().mapToLong(InterfaceStatsMinute::getErrorCount).sum();

            InterfaceStatsDto dto = new InterfaceStatsDto();
            String[] parts = key.split("#", 2);
            dto.setInterfacePath(parts[0]);
            dto.setHttpMethod(parts.length > 1 ? parts[1] : "GET");
            dto.setTotalCount(total);
            dto.setSlowCount(slow);
            dto.setErrorCount(error);
            dto.setSlowRate(total > 0 ? (double) slow / total * 100 : 0);
            dto.setErrorRate(total > 0 ? (double) error / total * 100 : 0);
            dto.setAvgMs(list.stream().mapToDouble(InterfaceStatsMinute::getAvgMs).average().orElse(0));
            dto.setMaxMs(list.stream().mapToLong(InterfaceStatsMinute::getMaxMs).max().orElse(0));
            dto.setP95Ms(list.stream().mapToLong(InterfaceStatsMinute::getP95Ms).max().orElse(0));
            dto.setP99Ms(list.stream().mapToLong(InterfaceStatsMinute::getP99Ms).max().orElse(0));
            result.add(dto);
        });

        // Sort
        Comparator<InterfaceStatsDto> comparator = switch (sort) {
            case "duration" -> Comparator.comparingDouble(InterfaceStatsDto::getAvgMs);
            case "slow_rate" -> Comparator.comparingDouble(InterfaceStatsDto::getSlowRate);
            case "count" -> Comparator.comparingLong(InterfaceStatsDto::getTotalCount);
            default -> Comparator.comparingDouble(InterfaceStatsDto::getSlowRate);
        };
        if ("desc".equalsIgnoreCase(order)) {
            comparator = comparator.reversed();
        }
        result.sort(comparator);

        // Pagination
        int from = (page - 1) * size;
        int to = Math.min(from + size, result.size());
        if (from >= result.size()) return List.of();
        return result.subList(from, to);
    }
}

package com.perfscope.server.job;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.perfscope.server.entity.InterfaceStatsHourly;
import com.perfscope.server.entity.InterfaceStatsMinute;
import com.perfscope.server.mapper.InterfaceStatsHourlyMapper;
import com.perfscope.server.mapper.InterfaceStatsMinuteMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class HourlyAggregationJob {

    private static final Logger log = LoggerFactory.getLogger(HourlyAggregationJob.class);

    private final InterfaceStatsMinuteMapper minuteMapper;
    private final InterfaceStatsHourlyMapper hourlyMapper;

    public HourlyAggregationJob(InterfaceStatsMinuteMapper minuteMapper, InterfaceStatsHourlyMapper hourlyMapper) {
        this.minuteMapper = minuteMapper;
        this.hourlyMapper = hourlyMapper;
    }

    @Scheduled(cron = "0 5 * * * ?") // Run at 5 minutes past each hour
    public void aggregate() {
        LocalDateTime end = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        LocalDateTime start = end.minusHours(1);

        log.info("[Perfscope] Hourly aggregation starting for {} ~ {}", start, end);

        List<InterfaceStatsMinute> minutes = minuteMapper.selectList(
                new QueryWrapper<InterfaceStatsMinute>()
                        .ge("stat_time", start)
                        .lt("stat_time", end));

        Map<String, List<InterfaceStatsMinute>> grouped = minutes.stream()
                .collect(Collectors.groupingBy(m -> m.getProjectId() + "#" + m.getInterfacePath() + "#" + m.getHttpMethod()));

        for (Map.Entry<String, List<InterfaceStatsMinute>> entry : grouped.entrySet()) {
            List<InterfaceStatsMinute> list = entry.getValue();
            String[] parts = entry.getKey().split("#", 3);

            long total = list.stream().mapToLong(InterfaceStatsMinute::getTotalCount).sum();
            long slow = list.stream().mapToLong(InterfaceStatsMinute::getSlowCount).sum();
            long error = list.stream().mapToLong(InterfaceStatsMinute::getErrorCount).sum();
            double avg = list.stream().mapToDouble(InterfaceStatsMinute::getAvgMs).average().orElse(0);
            long max = list.stream().mapToLong(InterfaceStatsMinute::getMaxMs).max().orElse(0);
            long p95 = list.stream().mapToLong(InterfaceStatsMinute::getP95Ms).max().orElse(0);
            long p99 = list.stream().mapToLong(InterfaceStatsMinute::getP99Ms).max().orElse(0);

            InterfaceStatsHourly hourly = new InterfaceStatsHourly();
            hourly.setProjectId(parts[0]);
            hourly.setInterfacePath(parts[1]);
            hourly.setHttpMethod(parts.length > 2 ? parts[2] : "GET");
            hourly.setStatDate(start.toLocalDate());
            hourly.setStatHour(start.getHour());
            hourly.setTotalCount(total);
            hourly.setSlowCount(slow);
            hourly.setErrorCount(error);
            hourly.setAvgMs(avg);
            hourly.setMaxMs(max);
            hourly.setP95Ms(p95);
            hourly.setP99Ms(p99);

            hourlyMapper.upsert(
                    hourly.getProjectId(), hourly.getInterfacePath(), hourly.getHttpMethod(),
                    hourly.getStatDate(), hourly.getStatHour(),
                    hourly.getTotalCount(), hourly.getSlowCount(), hourly.getErrorCount(),
                    hourly.getAvgMs(), hourly.getMaxMs(), hourly.getP95Ms(), hourly.getP99Ms()
            );
        }

        log.info("[Perfscope] Hourly aggregation completed: {} groups from {} minute records", grouped.size(), minutes.size());
    }
}

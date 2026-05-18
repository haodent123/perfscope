package com.perfscope.server.job;

import com.perfscope.server.config.PerfscopeProperties;
import com.perfscope.server.mapper.InterfaceStatsHourlyMapper;
import com.perfscope.server.mapper.InterfaceStatsMinuteMapper;
import com.perfscope.server.mapper.SlowRequestLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(DataRetentionJob.class);

    private final InterfaceStatsMinuteMapper minuteMapper;
    private final InterfaceStatsHourlyMapper hourlyMapper;
    private final SlowRequestLogMapper slowRequestLogMapper;
    private final PerfscopeProperties properties;

    public DataRetentionJob(InterfaceStatsMinuteMapper minuteMapper,
                            InterfaceStatsHourlyMapper hourlyMapper,
                            SlowRequestLogMapper slowRequestLogMapper,
                            PerfscopeProperties properties) {
        this.minuteMapper = minuteMapper;
        this.hourlyMapper = hourlyMapper;
        this.slowRequestLogMapper = slowRequestLogMapper;
        this.properties = properties;
    }

    @Scheduled(cron = "0 30 2 * * ?")
    public void cleanup() {
        log.info("[DataRetention] Starting cleanup job");

        int minuteDays = properties.getStorage().getMinuteRetentionDays();
        int hourlyDays = properties.getStorage().getHourlyRetentionDays();
        int slowLogDays = hourlyDays; // same as hourly

        // 1. Minute stats: retain N days
        LocalDateTime minuteCutoff = LocalDateTime.now().minusDays(minuteDays);
        int deletedMinute = minuteMapper.deleteBefore(minuteCutoff);
        log.info("[DataRetention] Deleted {} minute stats older than {}", deletedMinute, minuteCutoff);

        // 2. Hourly stats: retain N days
        LocalDateTime hourlyCutoff = LocalDateTime.now().minusDays(hourlyDays);
        int deletedHourly = hourlyMapper.deleteBefore(hourlyCutoff);
        log.info("[DataRetention] Deleted {} hourly stats older than {}", deletedHourly, hourlyCutoff);

        // 3. Slow request logs: retain N days
        LocalDateTime slowLogCutoff = LocalDateTime.now().minusDays(slowLogDays);
        int deletedSlowLog = slowRequestLogMapper.deleteBefore(slowLogCutoff);
        log.info("[DataRetention] Deleted {} slow request logs older than {}", deletedSlowLog, slowLogCutoff);

        log.info("[DataRetention] Cleanup completed");
    }
}

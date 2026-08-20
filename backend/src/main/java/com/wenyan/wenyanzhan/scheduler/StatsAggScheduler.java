package com.wenyan.wenyanzhan.scheduler;

import com.wenyan.wenyanzhan.service.StatsAggregationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class StatsAggScheduler {

    private final JobRunner jobRunner;
    private final StatsAggregationService statsAggregationService;

    @Scheduled(cron = "0 30 2 * * ?", zone = "UTC")
    public void aggregateDailyStats() {
        Map<String, Object> result = jobRunner.run(
                "stats_agg",
                () -> statsAggregationService.aggregateDaily(LocalDate.now(ZoneOffset.UTC).minusDays(1)));
        if (result != null) {
            log.info("daily learning stats aggregated: {}", result);
        }
    }
}

package com.wenyan.wenyanzhan.scheduler;

import com.wenyan.wenyanzhan.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class CleanupScheduler {

    private final JobRunner jobRunner;
    private final MaintenanceService maintenanceService;

    @Scheduled(cron = "0 0 * * * *", zone = "UTC")
    public void cleanupExpiredResources() {
        jobRunner.run("cleanup", () -> Map.of(
                "revoked_report_shares", maintenanceService.revokeExpiredReportShares(),
                "learning_events_cleanup", "retained_by_partition_policy"));
    }
}

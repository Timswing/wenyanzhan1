package com.wenyan.wenyanzhan.scheduler;

import com.wenyan.wenyanzhan.dto.response.ReviewGenerationSummary;
import com.wenyan.wenyanzhan.service.ReviewTaskFlowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewTaskScheduler {

    private final JobRunner jobRunner;
    private final ReviewTaskFlowService reviewTaskFlowService;

    @Scheduled(cron = "0 0 2 * * ?", zone = "UTC")
    public void generateDailyReviewTasks() {
        ReviewGenerationSummary summary = jobRunner.run(
                "review_gen", reviewTaskFlowService::generateTasksForAllDueUsers);
        if (summary != null) {
            log.info("review task generation completed: {}", summary);
        }
    }
}

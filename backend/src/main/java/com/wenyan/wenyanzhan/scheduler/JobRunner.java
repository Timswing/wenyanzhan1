package com.wenyan.wenyanzhan.scheduler;

import com.wenyan.wenyanzhan.entity.JobRuns;
import com.wenyan.wenyanzhan.service.JobRunsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Supplier;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobRunner {

    private final JobRunsService jobRunsService;

    public void run(String jobType, Runnable body) {
        run(jobType, () -> {
            body.run();
            return Map.of("completed", true);
        });
    }

    public <T> T run(String jobType, Supplier<T> body) {
        JobRuns jobRun = jobRunsService.start(jobType);
        try {
            T result = body.get();
            jobRunsService.finish(jobRun, result);
            return result;
        } catch (Exception exception) {
            jobRunsService.fail(jobRun, conciseError(exception));
            log.error("scheduled job failed: jobType={}, jobRunId={}",
                    jobType, jobRun.getId(), exception);
            return null;
        }
    }

    private String conciseError(Exception exception) {
        String message = exception.getMessage();
        String value = exception.getClass().getSimpleName()
                + (message == null || message.isBlank() ? "" : ": " + message);
        return value.length() <= 2000 ? value : value.substring(0, 2000);
    }
}

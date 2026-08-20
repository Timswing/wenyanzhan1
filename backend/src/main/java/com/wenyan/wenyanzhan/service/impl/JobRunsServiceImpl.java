package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.entity.JobRuns;
import com.wenyan.wenyanzhan.mapper.JobRunsMapper;
import com.wenyan.wenyanzhan.service.JobRunsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobRunsServiceImpl extends ServiceImpl<JobRunsMapper, JobRuns> implements JobRunsService {

    private static final int STATUS_RUNNING = 0;
    private static final int STATUS_SUCCESS = 1;
    private static final int STATUS_FAILED = 2;

    private final ObjectMapper objectMapper;

    @Override
    public JobRuns start(String jobType) {
        JobRuns jobRun = new JobRuns();
        jobRun.setJobType(jobType);
        jobRun.setStartedAt(LocalDateTime.now(ZoneOffset.UTC));
        jobRun.setStatus(STATUS_RUNNING);
        jobRun.setRequestId(UUID.randomUUID().toString().replace("-", ""));
        save(jobRun);
        return jobRun;
    }

    @Override
    public void finish(JobRuns jobRun, Object resultSummary) {
        if (jobRun == null || jobRun.getId() == null) {
            log.warn("JobRuns.finish called with null or unsaved jobRun");
            return;
        }
        JobRuns update = new JobRuns();
        update.setId(jobRun.getId());
        update.setStatus(STATUS_SUCCESS);
        update.setFinishedAt(LocalDateTime.now(ZoneOffset.UTC));
        update.setResult(serialize(resultSummary));
        updateById(update);
    }

    @Override
    public void fail(JobRuns jobRun, String error) {
        if (jobRun == null || jobRun.getId() == null) {
            log.warn("JobRuns.fail called with null or unsaved jobRun, error={}", error);
            return;
        }
        JobRuns update = new JobRuns();
        update.setId(jobRun.getId());
        update.setStatus(STATUS_FAILED);
        update.setFinishedAt(LocalDateTime.now(ZoneOffset.UTC));
        update.setError(error);
        updateById(update);
    }

    private String serialize(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof String s) {
            return s;
        }
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            log.warn("JobRuns result serialization failed", e);
            return null;
        }
    }
}

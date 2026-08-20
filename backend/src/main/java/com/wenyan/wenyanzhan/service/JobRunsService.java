package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.JobRuns;

public interface JobRunsService extends IService<JobRuns> {

    /**
     * 标记定时任务开始执行，写入一条 status=0（运行中）的记录。
     *
     * @param jobType 任务类型（review_gen/stats_agg/export_cleanup 等）
     * @return 已持久化的 JobRuns 实体（含自增 id），供后续 finish/fail 使用
     */
    JobRuns start(String jobType);

    /**
     * 标记定时任务成功完成，更新 status=1、finishedAt、result。
     *
     * @param jobRun        start() 返回的实体
     * @param resultSummary 结果摘要（会被序列化为 JSON 字符串），可为 null
     */
    void finish(JobRuns jobRun, Object resultSummary);

    /**
     * 标记定时任务执行失败，更新 status=2、finishedAt、error。
     *
     * @param jobRun start() 返回的实体
     * @param error  错误信息
     */
    void fail(JobRuns jobRun, String error);
}

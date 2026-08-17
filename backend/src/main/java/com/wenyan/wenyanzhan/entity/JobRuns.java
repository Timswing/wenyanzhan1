package com.wenyan.wenyanzhan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 定时任务执行记录
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("job_runs")
public class JobRuns implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 任务类型：review_gen/stats_agg/tts_gen/export_cleanup/code_check
     */
    @TableField("job_type")
    private String jobType;

    /**
     * 开始时间
     */
    @TableField("started_at")
    private LocalDateTime startedAt;

    /**
     * 结束时间
     */
    @TableField("finished_at")
    private LocalDateTime finishedAt;

    /**
     * 状态：0-运行中 1-成功 2-失败
     */
    @TableField("status")
    private Integer status;

    /**
     * 结果（JSON）
     */
    @TableField("result")
    private String result;

    /**
     * 错误信息
     */
    @TableField("error")
    private String error;

    /**
     * 幂等键
     */
    @TableField("request_id")
    private String requestId;
}

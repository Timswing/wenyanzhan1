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
 * 报告快照
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("report_snapshots")
public class ReportSnapshots implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 报告类型：day/week/month/custom
     */
    @TableField("report_type")
    private String reportType;

    /**
     * 日期范围
     */
    @TableField("date_range")
    private String dateRange;

    /**
     * 统计数据快照（JSON）
     */
    @TableField("stats")
    private String stats;

    /**
     * 统计口径版本
     */
    @TableField("calc_version")
    private String calcVersion;

    /**
     * 生成时间
     */
    @TableField("generated_at")
    private LocalDateTime generatedAt;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}

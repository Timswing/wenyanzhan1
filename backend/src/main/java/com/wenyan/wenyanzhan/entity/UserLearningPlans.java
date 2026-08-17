package com.wenyan.wenyanzhan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 学习计划
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("user_learning_plans")
public class UserLearningPlans implements Serializable {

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
     * 每日目标时长（分钟）
     */
    @TableField("daily_minutes")
    private Integer dailyMinutes;

    /**
     * 每日目标题数
     */
    @TableField("daily_question_count")
    private Integer dailyQuestionCount;

    /**
     * 背诵目标
     */
    @TableField("recitation_goal")
    private String recitationGoal;

    /**
     * 计划开始日期
     */
    @TableField("period_start")
    private LocalDate periodStart;

    /**
     * 计划结束日期
     */
    @TableField("period_end")
    private LocalDate periodEnd;

    /**
     * 提醒时间
     */
    @TableField("reminder_time")
    private LocalTime reminderTime;

    /**
     * 是否启用
     */
    @TableField("enabled")
    private Integer enabled;

    /**
     * 是否生效（同一用户仅一个）
     */
    @TableField("is_active")
    private Integer isActive;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}

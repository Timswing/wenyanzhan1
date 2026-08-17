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
 * 个人词条进度
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("user_word_progress")
public class UserWordProgress implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 进度ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 词条ID
     */
    @TableField("word_id")
    private Long wordId;

    /**
     * 掌握程度：0-100
     */
    @TableField("mastery")
    private Integer mastery;

    /**
     * 是否薄弱：0-正常 1-薄弱
     */
    @TableField("is_weak")
    private Integer isWeak;

    /**
     * 学习次数
     */
    @TableField("learn_count")
    private Integer learnCount;

    /**
     * 复习次数
     */
    @TableField(exist = false)
    private Integer reviewCount;

    /**
     * 错误次数
     */
    @TableField(exist = false)
    private Integer errorCount;

    /**
     * 上次学习时间
     */
    @TableField("last_learned_at")
    private LocalDateTime lastLearnedAt;

    /**
     * 下次复习时间
     */
    @TableField("next_review_at")
    private LocalDateTime nextReviewAt;

    /**
     * 复习间隔天数
     */
    @TableField("review_interval_days")
    private Integer reviewIntervalDays;

    /**
     * 状态：1-进行中 2-已掌握
     */
    @TableField("status")
    private Integer status;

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

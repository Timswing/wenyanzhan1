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
 * 错题本
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("wrong_questions")
public class WrongQuestions implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 错题ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 题目ID
     */
    @TableField("question_id")
    private Long questionId;

    /**
     * 错误次数
     */
    @TableField("wrong_count")
    private Integer wrongCount;

    /**
     * 正确次数（巩固期连续答对次数）
     */
    @TableField("correct_count")
    private Integer correctCount;

    /**
     * 是否巩固：0-未巩固 1-已巩固
     */
    @TableField("is_consolidated")
    private Integer isConsolidated;

    /**
     * 最近错误时间
     */
    @TableField("last_wrong_at")
    private LocalDateTime lastWrongAt;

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

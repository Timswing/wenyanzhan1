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
 * 练习作答
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("practice_attempts")
public class PracticeAttempts implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField(exist = false)
    private Long userId;

    /**
     * 会话ID
     */
    @TableField("session_id")
    private Long sessionId;

    /**
     * 题目ID
     */
    @TableField("question_id")
    private Long questionId;

    /**
     * 用户答案
     */
    @TableField("user_answer")
    private String userAnswer;

    /**
     * 是否正确：0-错误 1-正确
     */
    @TableField("is_correct")
    private Integer isCorrect;

    /**
     * 会话条目ID
     */
    @TableField("session_item_id")
    private Long sessionItemId;

    /**
     * 作答耗时（毫秒）
     */
    @TableField("duration_ms")
    private Integer durationMs;

    /**
     * 反馈时间
     */
    @TableField("feedback_at")
    private LocalDateTime feedbackAt;

    /**
     * 请求ID（幂等）
     */
    @TableField("request_id")
    private String requestId;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}

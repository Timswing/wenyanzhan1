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
 * 背诵作答
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("recitation_attempts")
public class RecitationAttempts implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 会话ID
     */
    @TableField("session_id")
    private Long sessionId;

    /**
     * 句子ID
     */
    @TableField("sentence_id")
    private Long sentenceId;

    /**
     * 用户答案
     */
    @TableField("answer")
    private String answer;

    /**
     * 是否正确
     */
    @TableField("is_correct")
    private Integer isCorrect;

    /**
     * 提示次数
     */
    @TableField("hint_count")
    private Integer hintCount;

    /**
     * 耗时（毫秒）
     */
    @TableField("duration_ms")
    private Integer durationMs;

    /**
     * 请求ID（幂等）
     */
    @TableField("request_id")
    private String requestId;

    /**
     * 命中挖空规则ID
     */
    @TableField("rule_id")
    private Long ruleId;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}

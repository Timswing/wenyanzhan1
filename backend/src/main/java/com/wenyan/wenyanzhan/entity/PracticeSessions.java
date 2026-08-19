package com.wenyan.wenyanzhan.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 练习会话
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("practice_sessions")
public class PracticeSessions implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 会话ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 题库ID
     */
    @TableField("bank_id")
    private Long bankId;

    /**
     * 模式：1-顺序 2-随机 3-专项 4-错题重练
     */
    @TableField("mode")
    private Integer mode;

    /**
     * 状态：0-进行中 1-已交卷 2-已删除
     */
    @TableField("status")
    private Integer status;

    /**
     * 会话配置（JSON）
     */
    @TableField("config")
    private String config;

    /**
     * 背诵篇目ID（mode=6 时）
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 结算得分（正确率*100）
     */
    @TableField("score")
    private BigDecimal score;

    /**
     * 开始时间
     */
    @TableField("started_at")
    private LocalDateTime startedAt;

    /**
     * 交卷时间
     */
    @TableField("submitted_at")
    private LocalDateTime submittedAt;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(exist = false)
    private LocalDateTime updatedAt;
}

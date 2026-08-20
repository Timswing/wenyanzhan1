package com.wenyan.wenyanzhan.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
 * 复习任务
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("review_tasks")
public class ReviewTasks implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 对象类型：word/article/question/knowledge_point
     */
    @TableField("object_type")
    private String objectType;

    /**
     * 对象ID
     */
    @TableField("object_id")
    private Long objectId;

    /**
     * 到期时间
     */
    @TableField("due_at")
    private LocalDateTime dueAt;

    /**
     * 优先级
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 状态：0-待办 1-完成 2-过期 3-取消
     */
    @TableField("status")
    private Integer status;

    /**
     * 来源
     */
    @TableField("source")
    private String source;

    /**
     * 完成时间
     */
    @TableField("completed_at")
    private LocalDateTime completedAt;

    /**
     * 答题请求幂等键。
     */
    @TableField("request_id")
    private String requestId;

    /**
     * 是否挂起（生成列，由 status=0 自动计算，禁止 insert/update）
     */
    @TableField(value = "pending_flag", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer pendingFlag;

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

    /**
     * 状态字符串（非持久化）：pending/completed/expired/cancelled
     */
    @TableField(exist = false)
    private String statusStr;
}

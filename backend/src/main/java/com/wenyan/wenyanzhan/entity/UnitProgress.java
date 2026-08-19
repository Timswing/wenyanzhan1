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
 * 单元闯关通过状态
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("unit_progress")
public class UnitProgress implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("unit_id")
    private Long unitId;

    @TableField("last_session_id")
    private Long lastSessionId;

    @TableField("best_score")
    private BigDecimal bestScore;

    @TableField("passed")
    private Integer passed;

    @TableField("passed_at")
    private LocalDateTime passedAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
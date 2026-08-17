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
 * 题库分组
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("question_banks")
public class QuestionBanks implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 题库ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 题库名称
     */
    @TableField("name")
    private String name;

    /**
     * 题库类型：1-单元闯关 2-独立刷题 3-专项 4-错题重练
     */
    @TableField("bank_type")
    private Integer bankType;

    /**
     * 单元ID
     */
    @TableField("unit_id")
    private Long unitId;

    /**
     * 状态：0-草稿 1-发布 2-下线
     */
    @TableField("status")
    private Integer status;

    /**
     * 内容版本号
     */
    @TableField("content_version")
    private Integer contentVersion;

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

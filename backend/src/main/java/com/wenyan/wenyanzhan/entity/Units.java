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
 * 学习单元
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("units")
public class Units implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 单元ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 单元名称
     */
    @TableField("name")
    private String name;

    /**
     * 排序序号
     */
    @TableField("sequence")
    private Integer sequence;

    /**
     * 状态：1-已发布
     */
    @TableField("status")
    private Integer status;

    /**
     * 内容版本
     */
    @TableField("content_version")
    private Integer contentVersion;

    /**
     * 单元词条数（非持久化，列表接口聚合后填充）
     */
    @TableField(exist = false)
    private Integer wordCount;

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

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
 * 篇目
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("articles")
public class Articles implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 篇目ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 篇目标题
     */
    @TableField("title")
    private String title;

    /**
     * 作者
     */
    @TableField("author")
    private String author;

    /**
     * 朝代
     */
    @TableField("dynasty")
    private String dynasty;

    /**
     * 来源
     */
    @TableField("source")
    private String source;

    /**
     * 状态：0-草稿 1-发布 2-下线
     */
    @TableField("status")
    private Integer status;

    /**
     * 简介
     */
    @TableField(exist = false)
    private String introduction;

    /**
     * 发布状态：0-未发布 1-已发布
     */
    @TableField(exist = false)
    private Integer publishedStatus;

    /**
     * 内容版本号
     */
    @TableField("content_version")
    private Integer contentVersion;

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

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}

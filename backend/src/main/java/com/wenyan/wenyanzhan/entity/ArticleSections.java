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
 * 篇目段落
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("article_sections")
public class ArticleSections implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 段落ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属篇目ID
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 段落顺序
     */
    @TableField("sequence")
    private Integer sequence;

    /**
     * 段落标题（如有）
     */
    @TableField("title")
    private String title;

    /**
     * 原文
     */
    @TableField("original_text")
    private String originalText;

    /**
     * 译文
     */
    @TableField("translation")
    private String translation;

    /**
     * 状态
     */
    @TableField("status")
    private Integer status;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}

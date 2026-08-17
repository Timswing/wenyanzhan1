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
 * 篇目句子
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("article_sentences")
public class ArticleSentences implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 句子ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属篇目ID
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 所属章节ID
     */
    @TableField("section_id")
    private Long sectionId;

    /**
     * 句子序号
     */
    @TableField("sequence")
    private Integer sequence;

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
     * 句序（与 sequence 保持一致的语义化名）
     */
    @TableField(exist = false)
    private Integer sentenceOrder;

    /**
     * 注释
     */
    @TableField(exist = false)
    private String annotation;

    /**
     * 创建时间
     */
    @TableField("created_at")
    private LocalDateTime createdAt;
}

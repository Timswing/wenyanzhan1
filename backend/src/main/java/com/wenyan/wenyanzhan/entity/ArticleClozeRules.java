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
 * 挖空规则
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("article_cloze_rules")
public class ArticleClozeRules implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 规则ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属篇目ID
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 所属句子ID
     */
    @TableField("sentence_id")
    private Long sentenceId;

    /**
     * 挖空类型
     */
    @TableField("cloze_type")
    private Integer clozeType;

    /**
     * 挖空位置
     */
    @TableField("position")
    private String position;

    /**
     * 答案
     */
    @TableField("answer")
    private String answer;

    /**
     * 提示
     */
    @TableField("hint")
    private String hint;

    /**
     * 内容版本
     */
    @TableField("content_version")
    private Integer contentVersion;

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

    /**
     * 更新时间
     */
    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
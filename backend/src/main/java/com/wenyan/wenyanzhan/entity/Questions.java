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
 * 题目
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("questions")
public class Questions implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 题目ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 题库ID
     */
    @TableField("bank_id")
    private Long bankId;

    /**
     * 单元ID
     */
    @TableField("unit_id")
    private Long unitId;

    /**
     * 文章ID
     */
    @TableField("article_id")
    private Long articleId;

    /**
     * 知识点ID
     */
    @TableField("knowledge_point_id")
    private Long knowledgePointId;

    /**
     * 题目类型：single_choice/multi_choice/translation/punctuation等
     */
    @TableField("question_type")
    private String questionType;

    /**
     * 答案类型：1-客观题 2-主观题
     */
    @TableField("answer_type")
    private Integer answerType;

    /**
     * 题干
     */
    @TableField("stem")
    private String stem;

    /**
     * 标准答案（多答案用|分隔）
     */
    @TableField("answer")
    private String answer;

    /**
     * 答案正则（模糊匹配）
     */
    @TableField("answer_regex")
    private String answerRegex;

    /**
     * 断句断点位置 如"3,7,12"
     */
    @TableField("answer_key")
    private String answerKey;

    /**
     * 解析
     */
    @TableField("analysis")
    private String analysis;

    /**
     * 难度：1-5
     */
    @TableField("difficulty")
    private Integer difficulty;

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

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
 * 题目快照（会话内题目稳定）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("practice_session_items")
public class PracticeSessionItems implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("session_id")
    private Long sessionId;

    @TableField("sequence")
    private Integer sequence;

    @TableField("question_id")
    private Long questionId;

    @TableField("stem")
    private String stem;

    @TableField("options_json")
    private String optionsJson;

    @TableField("answer")
    private String answer;

    @TableField("answer_regex")
    private String answerRegex;

    @TableField("answer_key")
    private String answerKey;

    @TableField("analysis")
    private String analysis;

    @TableField("question_type")
    private String questionType;

    @TableField("answer_type")
    private Integer answerType;

    @TableField("difficulty")
    private Integer difficulty;

    @TableField("content_version")
    private Integer contentVersion;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
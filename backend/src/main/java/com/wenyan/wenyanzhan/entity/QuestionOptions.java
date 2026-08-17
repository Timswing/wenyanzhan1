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
 * 题目选项
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("question_options")
public class QuestionOptions implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 选项ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 所属题目ID
     */
    @TableField("question_id")
    private Long questionId;

    /**
     * 选项序号
     */
    @TableField("sequence")
    private Integer sequence;

    /**
     * 选项文本
     */
    @TableField("option_text")
    private String optionText;

    /**
     * 是否正确答案：0-错误 1-正确
     */
    @TableField("is_correct")
    private Integer isCorrect;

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
}

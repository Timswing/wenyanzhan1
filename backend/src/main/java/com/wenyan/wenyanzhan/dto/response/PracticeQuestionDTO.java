package com.wenyan.wenyanzhan.dto.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 练习题目响应
 * 前端：GET /practice/sessions/{id}/questions 元素
 * 结构：{ id, stem, question_type, options: [{ key, text }] }
 */
@Data
public class PracticeQuestionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long sessionItemId;
    private String stem;
    private String questionType;
    private Integer answerType;
    private Boolean answered;
    /** 仅 answered=true 时返回 */
    private String answer;
    /** 仅 answered=true 时返回 */
    private String analysis;
    private List<OptionVO> options;

    @Data
    public static class OptionVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String key;
        private String text;
    }
}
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
    private String stem;
    private String questionType;
    private List<OptionVO> options;

    @Data
    public static class OptionVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private String key;
        private String text;
    }
}
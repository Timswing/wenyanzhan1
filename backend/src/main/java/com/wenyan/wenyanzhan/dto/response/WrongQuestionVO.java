package com.wenyan.wenyanzhan.dto.response;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class WrongQuestionVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long questionId;
    /** 题干（LEFT JOIN questions.stem） */
    private String questionContent;
    /** 题目类型：single_choice/multi_choice/translation/punctuation */
    private String questionType;
    /** 选项（真实化：question_options 映射 key/text，不含 is_correct） */
    private List<OptionItem> options;
    /** 标准答案 */
    private String correctAnswer;
    /** 解析 */
    private String analysis;
    private Integer wrongCount;
    private Integer correctCount;
    private Integer isConsolidated;
    private LocalDateTime lastWrongAt;
    private LocalDateTime createdAt;

    @Data
    public static class OptionItem implements Serializable {
        private static final long serialVersionUID = 1L;
        private String key;
        private String text;
    }
}
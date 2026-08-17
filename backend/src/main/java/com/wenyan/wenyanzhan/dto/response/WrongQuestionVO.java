package com.wenyan.wenyanzhan.dto.response;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class WrongQuestionVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long questionId;
    /** 题干（LEFT JOIN questions.stem） */
    private String questionContent;
    /** 题目类型：single_choice/multi_choice/translation/punctuation */
    private String questionType;
    /** 选项（questions 无单独 options 字段，暂存题干/答案占位；后续扩展 Options 表再改） */
    private String options;
    /** 标准答案 */
    private String correctAnswer;
    /** 解析 */
    private String analysis;
    private Integer wrongCount;
    private Integer correctCount;
    private Integer isConsolidated;
    private LocalDateTime lastWrongAt;
    private LocalDateTime createdAt;
}

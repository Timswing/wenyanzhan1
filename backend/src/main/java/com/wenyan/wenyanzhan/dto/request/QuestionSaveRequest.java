package com.wenyan.wenyanzhan.dto.request;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 题目保存请求（含可选选项列表，戊-任务1 教师题库管理使用）
 * 字段与 Questions 实体对齐，options 为空时仅保存题目本体。
 */
@Data
public class QuestionSaveRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long bankId;
    private Long unitId;
    private Long articleId;
    private Long knowledgePointId;
    private String questionType;
    private Integer answerType;
    private String stem;
    private String answer;
    private String answerRegex;
    private String answerKey;
    private String analysis;
    private Integer difficulty;
    private Integer status;

    /** 选项（可选）：sequence 由后端按列表顺序生成 */
    private List<OptionDraft> options;

    @Data
    public static class OptionDraft implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 选项文本 */
        private String text;
        /** 是否正确答案：1-是 0-否 */
        private Integer isCorrect;
    }
}

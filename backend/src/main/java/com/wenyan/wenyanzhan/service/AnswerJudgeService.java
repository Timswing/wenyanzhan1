package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.entity.PracticeSessionItems;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 统一答案判定引擎（练习 / 闯关 / 背诵同口径）。
 */
public interface AnswerJudgeService {

    /**
     * 从题目快照行判定（生产链路：练习/闯关）。
     */
    JudgeResult judge(PracticeSessionItems item, String userAnswer);

    /**
     * 从题目 + 选项判定（通用，测试驱动）。
     */
    JudgeResult judge(Questions question, List<QuestionOptions> options, String userAnswer);

    @Data
    @AllArgsConstructor
    class JudgeResult {
        private boolean isCorrect;
        /** 标准答案：客观题=字母，主观题=命中的标准答案/answer，断句=answer_key */
        private String standardAnswer;
        /** SINGLE_CHOICE/MULTI_CHOICE/MULTI_ANSWER/REGEX/LENIENT/PUNCTUATION */
        private String matchedRule;
    }
}
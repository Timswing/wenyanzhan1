package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.entity.PracticeSessionItems;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.service.impl.AnswerJudgeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 统一判定引擎单测（纯单元，不依赖 DB/Spring）。
 */
class AnswerJudgeServiceTest {

    private AnswerJudgeService service;

    @BeforeEach
    void setUp() {
        service = new AnswerJudgeServiceImpl();
    }

    /** 单选：选项 B 正确，答 B 判对。 */
    @Test
    void singleChoiceCorrectLetter() {
        Questions q = question("single_choice", 1, "B", null, null);
        List<QuestionOptions> opts = List.of(
                option(0, "选项甲", 0),
                option(1, "选项乙", 1),
                option(2, "选项丙", 0));

        AnswerJudgeService.JudgeResult r = service.judge(q, opts, "B");

        assertTrue(r.isCorrect());
        assertEquals("B", r.getStandardAnswer());
        assertEquals("SINGLE_CHOICE", r.getMatchedRule());
    }

    /** 多选：AB 为正确，乱序 BA 判对，标准答案归一为 AB。 */
    @Test
    void multiChoiceUnordered() {
        Questions q = question("multi_choice", 1, null, null, null);
        List<QuestionOptions> opts = List.of(
                option(0, "A项", 1),
                option(1, "B项", 1),
                option(2, "C项", 0));

        AnswerJudgeService.JudgeResult r = service.judge(q, opts, "BA");

        assertTrue(r.isCorrect());
        assertEquals("AB", r.getStandardAnswer());
        assertEquals("MULTI_CHOICE", r.getMatchedRule());
    }

    /** 主观多答案（| 分隔）：命中任一判对。 */
    @Test
    void multiAnswerPipe() {
        Questions q = question("translation", 2, "认为|以为", null, null);

        AnswerJudgeService.JudgeResult r = service.judge(q, null, "认为");

        assertTrue(r.isCorrect());
        assertEquals("认为", r.getStandardAnswer());
        assertEquals("MULTI_ANSWER", r.getMatchedRule());
    }

    /** 主观正则命中。 */
    @Test
    void regexMatch() {
        Questions q = question("translation", 2, "高兴", "(高兴|开心)", null);

        AnswerJudgeService.JudgeResult r = service.judge(q, null, "开心");

        assertTrue(r.isCorrect());
        assertEquals("REGEX", r.getMatchedRule());
    }

    /** 宽松兜底：全角逗号归一后判对。 */
    @Test
    void lenientNormalizeFullWidthComma() {
        Questions q = question("translation", 2, "a,b", null, null);

        AnswerJudgeService.JudgeResult r = service.judge(q, null, "a，b");

        assertTrue(r.isCorrect());
        assertEquals("LENIENT", r.getMatchedRule());
    }

    /** 宽松兜底：大小写 + 多余空格折叠 + 末尾标点剥离后判对。 */
    @Test
    void lenientNormalizeWhitespaceAndTrailingPunct() {
        Questions q = question("translation", 2, "Hello world", null, null);

        AnswerJudgeService.JudgeResult r = service.judge(q, null, "hello  world。");

        assertTrue(r.isCorrect());
        assertEquals("LENIENT", r.getMatchedRule());
    }

    /** 断句：answer 存字母标号集合，乱序输入判对。 */
    @Test
    void punctuationLetterSet() {
        Questions q = question("punctuation", 2, "CDF", null, "4,6,9");

        AnswerJudgeService.JudgeResult r = service.judge(q, null, "FDC");

        assertTrue(r.isCorrect());
        assertEquals("PUNCTUATION", r.getMatchedRule());
    }

    /** 空输入：不判对。 */
    @Test
    void nullOrBlankInput() {
        Questions q = question("single_choice", 1, "B", null, null);
        List<QuestionOptions> opts = List.of(option(1, "乙", 1));

        AnswerJudgeService.JudgeResult r = service.judge(q, opts, null);

        assertFalse(r.isCorrect());
        assertNull(r.getMatchedRule());
    }

    /** 错误输入判错。 */
    @Test
    void wrongInput() {
        Questions q = question("single_choice", 1, "B", null, null);
        List<QuestionOptions> opts = List.of(
                option(0, "甲", 0),
                option(1, "乙", 1));

        AnswerJudgeService.JudgeResult r = service.judge(q, opts, "A");

        assertFalse(r.isCorrect());
        assertEquals("SINGLE_CHOICE", r.getMatchedRule());
    }

    /** 快照行 options_json 解析：小写输入归一后判对。 */
    @Test
    void judgeFromSnapshotJson() {
        PracticeSessionItems item = new PracticeSessionItems();
        item.setQuestionType("single_choice");
        item.setAnswerType(1);
        item.setOptionsJson("[{\"key\":\"A\",\"text\":\"甲\",\"is_correct\":0},"
                + "{\"key\":\"B\",\"text\":\"乙\",\"is_correct\":1},"
                + "{\"key\":\"C\",\"text\":\"丙\",\"is_correct\":0}]");

        AnswerJudgeService.JudgeResult r = service.judge(item, "b");

        assertTrue(r.isCorrect());
        assertEquals("B", r.getStandardAnswer());
    }

    private Questions question(String type, int answerType, String answer, String regex, String key) {
        Questions q = new Questions();
        q.setQuestionType(type);
        q.setAnswerType(answerType);
        q.setAnswer(answer);
        q.setAnswerRegex(regex);
        q.setAnswerKey(key);
        return q;
    }

    private QuestionOptions option(int sequence, String text, int isCorrect) {
        QuestionOptions o = new QuestionOptions();
        o.setSequence(sequence);
        o.setOptionText(text);
        o.setIsCorrect(isCorrect);
        return o;
    }
}
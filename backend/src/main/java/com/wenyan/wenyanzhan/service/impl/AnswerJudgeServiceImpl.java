package com.wenyan.wenyanzhan.service.impl;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.entity.PracticeSessionItems;
import com.wenyan.wenyanzhan.entity.QuestionOptions;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.service.AnswerJudgeService;
import com.wenyan.wenyanzhan.utils.TextNormalizer;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * 统一答案判定引擎：客观题按选项 is_correct 推断字母比对；主观题多答案/正则/宽松三级短路；
 * 断句题按字母集合比对。练习/闯关/背诵同口径复用。
 */
@Service
public class AnswerJudgeServiceImpl implements AnswerJudgeService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public JudgeResult judge(PracticeSessionItems item, String userAnswer) {
        List<Character> correctLetters = collectCorrectLettersFromJson(item == null ? null : item.getOptionsJson());
        return judgeInternal(
                item == null ? null : item.getQuestionType(),
                item == null ? null : item.getAnswerType(),
                item == null ? null : item.getAnswer(),
                item == null ? null : item.getAnswerRegex(),
                item == null ? null : item.getAnswerKey(),
                correctLetters,
                userAnswer);
    }

    @Override
    public JudgeResult judge(Questions question, List<QuestionOptions> options, String userAnswer) {
        List<Character> correctLetters = collectCorrectLetters(options);
        return judgeInternal(
                question == null ? null : question.getQuestionType(),
                question == null ? null : question.getAnswerType(),
                question == null ? null : question.getAnswer(),
                question == null ? null : question.getAnswerRegex(),
                question == null ? null : question.getAnswerKey(),
                correctLetters,
                userAnswer);
    }

    /**
     * 核心判定（按序短路）。
     *
     * @param correctLetters 客观题正确选项字母（option 列表顺序推导）；主观/断句为空
     */
    private JudgeResult judgeInternal(String questionType, Integer answerType, String answer,
                                      String answerRegex, String answerKey,
                                      List<Character> correctLetters, String userAnswer) {
        if (userAnswer == null || userAnswer.isBlank()) {
            return new JudgeResult(false, null, null);
        }

        // 断句题优先：answer 存答案标号字母（如 CDF），无序集合比对
        if ("punctuation".equalsIgnoreCase(questionType)) {
            String standard = sortedLetters(answer);
            String user = sortedLetters(userAnswer);
            boolean correct = !standard.isEmpty() && standard.equals(user);
            return new JudgeResult(correct, answer, "PUNCTUATION");
        }

        // 客观题
        if (Integer.valueOf(1).equals(answerType)) {
            if ("multi_choice".equalsIgnoreCase(questionType)) {
                String standard = sortedLetters(correctLetters);
                String user = sortedLetters(userAnswer);
                return new JudgeResult(standard.equals(user), standard, "MULTI_CHOICE");
            }
            String correct = correctLetters.isEmpty() ? null : String.valueOf(correctLetters.get(0));
            String user = userAnswer.trim().toUpperCase();
            return new JudgeResult(user.equals(correct), correct, "SINGLE_CHOICE");
        }

        // 主观题三级短路
        String trimmed = userAnswer.trim();
        String multi = multiAnswerMatch(answer, trimmed);
        if (multi != null) {
            return new JudgeResult(true, multi, "MULTI_ANSWER");
        }
        if (answerRegex != null && !answerRegex.isBlank()) {
            try {
                if (Pattern.matches(answerRegex, trimmed)) {
                    return new JudgeResult(true, answer, "REGEX");
                }
            } catch (PatternSyntaxException ignored) {
                // 非法正则视为未配置，落入宽松兜底
            }
        }
        boolean lenient = TextNormalizer.normalize(trimmed).equals(TextNormalizer.normalize(answer));
        return new JudgeResult(lenient, answer, "LENIENT");
    }

    /** 从快照 options_json 提取正确选项字母（key 已为字母）。 */
    private List<Character> collectCorrectLettersFromJson(String optionsJson) {
        List<Character> letters = new ArrayList<>();
        if (optionsJson == null || optionsJson.isBlank()) {
            return letters;
        }
        try {
            OptionJson[] arr = MAPPER.readValue(optionsJson, OptionJson[].class);
            for (OptionJson o : arr) {
                if (Integer.valueOf(1).equals(o.isCorrect)) {
                    Character c = firstLetter(o.key);
                    if (c != null) letters.add(c);
                }
            }
        } catch (Exception ignored) {
            // options_json 非法时按无正确选项处理（客观题将判错）
        }
        return letters;
    }

    /** 从选项列表提取正确选项字母（按列表顺序映射 A/B/C/D，与前端展示口径一致）。 */
    private List<Character> collectCorrectLetters(List<QuestionOptions> options) {
        List<Character> letters = new ArrayList<>();
        if (options == null) {
            return letters;
        }
        for (int i = 0; i < options.size(); i++) {
            if (Integer.valueOf(1).equals(options.get(i).getIsCorrect())) {
                letters.add((char) ('A' + i));
            }
        }
        return letters;
    }

    /** 多答案（| 分隔）命中：返回命中的标准答案，未命中返回 null。 */
    private String multiAnswerMatch(String answer, String user) {
        if (answer == null) {
            return null;
        }
        for (String part : answer.split("\\|")) {
            if (part != null && !part.isBlank() && part.trim().equalsIgnoreCase(user)) {
                return part.trim();
            }
        }
        return null;
    }

    /** 提取字符串中所有英文字母，去重并按 A-Z 排序拼接。 */
    private static String sortedLetters(String s) {
        if (s == null) {
            return "";
        }
        TreeSet<Character> set = new TreeSet<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetter(c)) {
                set.add(Character.toUpperCase(c));
            }
        }
        StringBuilder sb = new StringBuilder();
        for (char c : set) {
            sb.append(c);
        }
        return sb.toString();
    }

    private static String sortedLetters(List<Character> letters) {
        TreeSet<Character> set = new TreeSet<>(letters);
        StringBuilder sb = new StringBuilder();
        for (char c : set) {
            sb.append(c);
        }
        return sb.toString();
    }

    /** key 字符串首字母（大写），非字母回 null。 */
    private static Character firstLetter(String key) {
        if (key == null) {
            return null;
        }
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (Character.isLetter(c)) {
                return Character.toUpperCase(c);
            }
        }
        return null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class OptionJson {
        @JsonProperty("key")
        String key;
        @JsonProperty("is_correct")
        Integer isCorrect;
    }
}
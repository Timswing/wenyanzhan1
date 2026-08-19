package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.request.PracticeCreateRequest;
import com.wenyan.wenyanzhan.dto.response.PracticeQuestionDTO;
import com.wenyan.wenyanzhan.entity.PracticeSessions;
import com.wenyan.wenyanzhan.entity.Questions;

import java.util.List;
import java.util.Map;

/**
 * 练习/闯关共用的抽题、快照、判分、结算编排服务。
 */
public interface PracticeFlowService {

    /**
     * 抽题生成练习会话 + 落快照。
     */
    PracticeSessions createSession(PracticeCreateRequest req, Long userId);

    /**
     * 读取会话题目清单（含答题状态；仅已答题目回填答案/解析）。
     */
    List<PracticeQuestionDTO> listQuestions(Long sessionId, Long userId);

    /**
     * 提交单题作答：判分 + 幂等 + 错题本联动。
     */
    Map<String, Object> submitAnswer(Long sessionId, Long sessionItemId,
                                     String userAnswer, String requestId,
                                     Integer durationMs, Long userId);

    /**
     * 交卷：结算 score / submitted_at / status。
     */
    void submitSession(Long sessionId, Long userId);

    /**
     * 为会话生成并落库题目快照（练习与闯关共用的底层能力）。
     */
    void persistSnapshot(Long sessionId, List<Questions> questions);
}
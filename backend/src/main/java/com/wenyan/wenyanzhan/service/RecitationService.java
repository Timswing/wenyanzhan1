package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.response.RecitationSessionDTO;

import java.util.Map;

public interface RecitationService {

    /**
     * 创建背诵会话（mode=6）：读取篇目句子 + 有效挖空规则，返回句子与挖空题面。
     */
    RecitationSessionDTO createSession(Long articleId, Long userId);

    /**
     * 提交单句挖空答案：BR-04 标准化判定 + 幂等防重。
     */
    Map<String, Object> submitAnswer(Long sessionId, Long sentenceId, Long ruleId,
                                     String answer, Integer hintCount, Integer durationMs,
                                     String requestId);
}
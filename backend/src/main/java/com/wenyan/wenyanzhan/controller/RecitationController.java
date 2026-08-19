package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.RecitationSessionDTO;
import com.wenyan.wenyanzhan.service.RecitationService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 背诵控制器：创建背诵会话（含挖空题面） + 提交挖空答案（BR-04 判定）。
 */
@RestController
@RequestMapping("/api/recitation")
@RequiredArgsConstructor
public class RecitationController {

    private final RecitationService recitationService;

    @PostMapping("/sessions")
    public ApiResponse<RecitationSessionDTO> createSession(@RequestBody Map<String, Object> body,
                                                           HttpServletRequest httpRequest) {
        Object aid = body.get("article_id");
        if (!(aid instanceof Number)) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少 article_id");
        }
        Long articleId = ((Number) aid).longValue();
        return ApiResponse.success(recitationService.createSession(articleId, resolveUserId(httpRequest)));
    }

    @PostMapping("/sessions/{id}/answers")
    public ApiResponse<Map<String, Object>> submitAnswer(@PathVariable Long id,
                                                         @RequestBody Map<String, Object> body) {
        Long sentenceId = toLong(body.get("sentence_id"));
        Long ruleId = toLong(body.get("rule_id"));
        String answer = body.get("answer") == null ? null : String.valueOf(body.get("answer"));
        Integer hintCount = toInt(body.get("hint_count"));
        Integer durationMs = toInt(body.get("duration_ms"));
        String requestId = body.get("request_id") == null ? null : String.valueOf(body.get("request_id"));
        return ApiResponse.success(recitationService.submitAnswer(
                id, sentenceId, ruleId, answer, hintCount, durationMs, requestId));
    }

    private Long resolveUserId(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return userId == null ? 1L : userId;
    }

    private Long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : null;
    }

    private Integer toInt(Object o) {
        return o instanceof Number n ? n.intValue() : null;
    }
}
package com.wenyan.wenyanzhan.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.entity.LearningEvents;
import com.wenyan.wenyanzhan.entity.TtsAssets;
import com.wenyan.wenyanzhan.mapper.LearningEventsMapper;
import com.wenyan.wenyanzhan.mapper.TtsAssetsMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * TTS 资源与播放事件（/api/tts）：后端只下发资源清单 + 记录播放事件，合成由前端 Web Speech API 兜底。
 */
@RestController
@RequestMapping("/api/tts")
@RequiredArgsConstructor
public class TtsController {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Set<String> VALID_EVENTS = Set.of("play", "pause", "complete");

    private final TtsAssetsMapper ttsAssetsMapper;
    private final LearningEventsMapper learningEventsMapper;

    @GetMapping("/assets")
    public ApiResponse<Map<String, Object>> assets(@RequestParam("article_id") Long articleId,
                                                   @RequestParam(required = false) Integer scope) {
        List<TtsAssets> list = ttsAssetsMapper.selectByArticle(articleId, scope);
        List<Map<String, Object>> assets = list.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("scope", a.getScope());
            m.put("ref_id", a.getRefId());
            m.put("audio_url", a.getAudioUrl());
            m.put("duration_ms", a.getDurationMs());
            m.put("voice", a.getVoice());
            return m;
        }).collect(Collectors.toList());

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("assets", assets);
        resp.put("engine_hint", "web_speech");
        return ApiResponse.success(resp);
    }

    @PostMapping("/play-events")
    public ApiResponse<Void> playEvent(@RequestBody Map<String, Object> body, HttpServletRequest httpRequest) {
        String event = body.get("event") == null ? null : String.valueOf(body.get("event"));
        if (event == null || !VALID_EVENTS.contains(event)) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "event 非法");
        }
        String requestId = body.get("request_id") == null ? null : String.valueOf(body.get("request_id"));
        if (requestId == null || requestId.isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "缺少 request_id");
        }
        if (learningEventsMapper.selectByRequestId(requestId) != null) {
            return ApiResponse.success(null, "已记录");
        }

        LearningEvents e = new LearningEvents();
        e.setUserId(resolveUserId(httpRequest));
        e.setEventType("tts_play");
        e.setObjectType("article");
        e.setObjectId(toLong(body.get("article_id")));
        e.setPayload(toJson(payload(event, toLong(body.get("sentence_id")), toLong(body.get("position_ms")))));
        e.setRequestId(requestId);
        e.setCreatedAt(LocalDateTime.now());
        // TODO: 甲 LearningEventsService 合入后切换为 record(...)
        learningEventsMapper.insert(e);
        return ApiResponse.success(null, "已记录");
    }

    private Map<String, Object> payload(String event, Long sentenceId, Long positionMs) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("event", event);
        m.put("sentence_id", sentenceId);
        m.put("position_ms", positionMs);
        return m;
    }

    private String toJson(Map<String, Object> payload) {
        try {
            return MAPPER.writeValueAsString(payload);
        } catch (Exception e) {
            return "{}";
        }
    }

    private Long resolveUserId(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return userId == null ? 1L : userId;
    }

    private Long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : null;
    }
}
package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.entity.LearningEvents;
import com.wenyan.wenyanzhan.mapper.LearningEventsMapper;
import com.wenyan.wenyanzhan.service.LearningEventsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LearningEventsServiceImpl extends ServiceImpl<LearningEventsMapper, LearningEvents>
        implements LearningEventsService {

    private final ObjectMapper objectMapper;

    @Override
    public LearningEvents record(Long userId, String eventType, String objectType, Long objectId,
                                 Object payload, String requestId) {
        try {
            boolean callerProvidedId = requestId != null && !requestId.isBlank();
            String resolvedRequestId = callerProvidedId ? requestId : generateRequestId();

            // 幂等查重：调用方传入 requestId 时，先查是否已存在
            // 分区表 UNIQUE(request_id, created_at) 不能防止跨毫秒/跨月重复，必须应用层查重
            if (callerProvidedId) {
                LearningEvents existing = baseMapper.selectByRequestId(resolvedRequestId);
                if (existing != null) {
                    log.debug("learning_events duplicate request_id={}, returning existing record id={}",
                            resolvedRequestId, existing.getId());
                    return existing;
                }
            }

            LearningEvents event = new LearningEvents();
            event.setUserId(userId);
            event.setEventType(eventType);
            event.setObjectType(objectType);
            event.setObjectId(objectId);
            event.setPayload(serializePayload(payload));
            event.setRequestId(resolvedRequestId);
            event.setCreatedAt(LocalDateTime.now(ZoneOffset.UTC));
            save(event);
            return event;
        } catch (DuplicateKeyException e) {
            // 极端并发：同毫秒插入，唯一键 (request_id, created_at) 命中，查回已有记录
            log.warn("learning_events duplicate key on insert, requestId={}, attempting to reload",
                    requestId, e);
            try {
                LearningEvents existing = baseMapper.selectByRequestId(
                        requestId != null && !requestId.isBlank() ? requestId : "");
                if (existing != null) {
                    return existing;
                }
            } catch (Exception ex) {
                log.warn("learning_events reload after DuplicateKeyException failed", ex);
            }
            log.warn("learning_events record failed after DuplicateKeyException recovery: userId={}, eventType={}",
                    userId, eventType, e);
            return null;
        } catch (Exception e) {
            // best-effort：埋点失败不阻断主业务，记录 warn，返回 null
            log.warn("learning_events record failed: userId={}, eventType={}, objectType={}, objectId={}",
                    userId, eventType, objectType, objectId, e);
            return null;
        }
    }

    private String serializePayload(Object payload) {
        if (payload == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.warn("payload serialization failed: {}", payload, e);
            return null;
        }
    }

    private String generateRequestId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}

package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.LearningEvents;

public interface LearningEventsService extends IService<LearningEvents> {

    /**
     * 记录学习事件（埋点），支持 requestId 幂等。
     *
     * 幂等策略：写入前按 requestId 查询；重复 requestId 返回已有记录（replay），
     * 不依赖 UNIQUE(request_id, created_at)（分区表该唯一键不保证跨月/跨毫秒幂等）。
     *
     * 失败策略：best-effort——事件写入失败不回滚主业务，异常只 log.warn，
     * 返回 null 标识失败；调用方需检查返回值。核心事件若必须落库应在此方法外加事务保障。
     *
     * @param userId     用户ID
     * @param eventType  事件类型（learn/answer/recite/review 等）
     * @param objectType 对象类型（word/article/question 等）
     * @param objectId   对象ID
     * @param payload    载荷数据（会被 Jackson 序列化为 JSON 字符串），可为 null
     * @param requestId  请求幂等ID，为空则自动生成 UUID
     * @return 已持久化的 LearningEvents 记录；若为重复 requestId 返回已有记录；写入失败返回 null
     */
    LearningEvents record(Long userId, String eventType, String objectType, Long objectId,
                          Object payload, String requestId);
}

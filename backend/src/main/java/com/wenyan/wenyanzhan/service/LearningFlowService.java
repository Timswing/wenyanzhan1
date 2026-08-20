package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.LearnResult;

/**
 * 学习流程编排服务——协调掌握度算法、进度持久化与事件埋点
 */
public interface LearningFlowService {

    /**
     * 标记词条为"已学"。
     * <ul>
     *   <li>首次学习：初始化进度（mastery=20, interval=1天, learn_count=1）</li>
     *   <li>已存在：仅 learn_count+1, last_learned_at=now，不改变掌握度</li>
     *   <li>无论哪条分支，末尾写入 learning_events（word_learn 事件）</li>
     * </ul>
     *
     * @param userId    用户ID（调用方已做兜底处理，不为 null）
     * @param wordId    词条ID
     * @param requestId 请求幂等ID，可为 null（null 时由 LearningEventsService 自动生成 UUID）
     * @return 更新后的学习进度摘要
     */
    LearnResult learnWord(Long userId, Long wordId, String requestId);
}

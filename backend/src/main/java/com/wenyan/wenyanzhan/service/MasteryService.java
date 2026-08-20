package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.MasteryResult;

/**
 * SM-2 改进版掌握度算法服务（对应 mastery-algorithm.md）
 */
public interface MasteryService {

    /**
     * 首次学习：初始化词条进度（mastery=20, streak=0, error_count=0, interval=1天）
     * 若已存在进度记录则直接返回当前记录，不重复插入。
     *
     * @param userId 用户ID
     * @param wordId 词条ID
     * @return 首次学习后的掌握度结果
     */
    MasteryResult onFirstLearn(Long userId, Long wordId);

    /**
     * 答题后更新掌握度（包含时间衰减、升降计算、间隔调度、薄弱判定）
     *
     * @param userId     用户ID
     * @param wordId     词条ID
     * @param isCorrect  本次是否答对
     * @param difficulty 题目难度（1-5）
     * @return 更新后的掌握度结果
     * @throws IllegalStateException 若该词条尚未初始化（未调用过 onFirstLearn）
     */
    MasteryResult onAnswer(Long userId, Long wordId, boolean isCorrect, Integer difficulty);
}

package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.PracticeAttempts;

import java.util.List;

public interface PracticeAttemptsService extends IService<PracticeAttempts> {

    /**
     * 条件分页查询练习作答记录
     */
    IPage<PracticeAttempts> selectPageWithCondition(Page<PracticeAttempts> page, Long sessionId, Long questionId, Integer isCorrect);

    /**
     * 根据ID列表批量查询练习作答记录
     */
    List<PracticeAttempts> selectByIds(List<Long> ids);

    /**
     * 根据会话ID查询练习作答记录
     */
    List<PracticeAttempts> selectBySessionId(Long sessionId);

    /**
     * 根据题目ID查询练习作答记录
     */
    List<PracticeAttempts> selectByQuestionId(Long questionId);

    /**
     * 统计会话总答题数
     */
    int countBySessionId(Long sessionId);

    /**
     * 统计会话正确答题数
     */
    int countCorrectBySessionId(Long sessionId);

    /**
     * 删除会话下全部作答记录
     */
    int deleteBySessionId(Long sessionId);

    /**
     * 批量插入作答记录
     */
    int insertBatch(List<PracticeAttempts> list);
}

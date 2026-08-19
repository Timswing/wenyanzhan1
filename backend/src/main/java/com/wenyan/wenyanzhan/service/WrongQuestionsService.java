package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.WrongQuestions;

import java.time.LocalDateTime;
import java.util.List;

public interface WrongQuestionsService extends IService<WrongQuestions> {

    /**
     * 条件分页查询错题记录
     */
    IPage<WrongQuestions> selectPageWithCondition(Page<WrongQuestions> page, Long userId, Integer isConsolidated);

    /**
     * 根据ID列表批量查询错题记录
     */
    List<WrongQuestions> selectByIds(List<Long> ids);

    /**
     * 根据用户ID查询错题记录
     */
    List<WrongQuestions> selectByUserId(Long userId);

    /**
     * 根据用户ID查询错题记录（按最后错误时间倒序）
     */
    List<WrongQuestions> selectByUserIdOrderByLastWrongAtDesc(Long userId);

    /**
     * 查询单条错题记录（upsert 判断用）
     */
    WrongQuestions selectByUserIdAndQuestionId(Long userId, Long questionId);

    /**
     * 错误次数+1 并更新最后错误时间
     */
    int incrementWrongCount(Long userId, Long questionId, LocalDateTime lastWrongAt);

    /**
     * 巩固期连续答对次数+1（答对时调用）
     */
    int incrementCorrectCount(Long userId, Long questionId);

    /**
     * 标记错题为已巩固/未巩固
     */
    int updateConsolidatedStatus(Long id, Integer isConsolidated);

    /**
     * 统计用户错题数量
     */
    int countByUserId(Long userId);

    /**
     * 根据用户ID删除全部错题（用户注销时用）
     */
    int deleteByUserId(Long userId);

    /**
     * 根据题目ID删除全部错题记录（题目删除时清理）
     */
    int deleteByQuestionId(Long questionId);
}

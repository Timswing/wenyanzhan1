package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.UserWordProgress;

import java.time.LocalDateTime;
import java.util.List;

public interface UserWordProgressService extends IService<UserWordProgress> {

    /**
     * 条件分页查询用户词条学习进度
     */
    IPage<UserWordProgress> selectPageWithCondition(Page<UserWordProgress> page, Long userId, Integer isWeak, Integer status);

    /**
     * 根据ID列表批量查询用户词条进度
     */
    List<UserWordProgress> selectByIds(List<Long> ids);

    /**
     * 根据用户ID查询词条进度
     */
    List<UserWordProgress> selectByUserId(Long userId);

    /**
     * 根据用户ID查询薄弱词条进度
     */
    List<UserWordProgress> selectWeakByUserId(Long userId);

    /**
     * 查询单条进度（upsert 判断用）
     */
    UserWordProgress selectByUserIdAndWordId(Long userId, Long wordId);

    /**
     * 查询到期需复习的词条（next_review_at <= 指定时间 且 status=1 进行中）
     */
    List<UserWordProgress> selectDueReviewByUserId(Long userId, LocalDateTime beforeTime);

    /**
     * 统计用户已掌握词条数（status=2）
     */
    int countMasteredByUserId(Long userId);

    /**
     * 统计用户词条进度总数
     */
    int countByUserId(Long userId);

    /**
     * 更新掌握度、复习间隔、下次复习时间和答题计数。
     */
    int updateProgress(Long userId, Long wordId, Integer mastery, Integer isWeak,
                       Integer errorCount, Integer streak,
                       LocalDateTime lastLearnedAt, LocalDateTime nextReviewAt,
                       Integer reviewIntervalDays, Integer status);

    /**
     * 仅增加学习次数并刷新最后学习时间（不改变掌握度、间隔等）——用于"标记已学"接口
     */
    int incrementLearnCount(Long userId, Long wordId, LocalDateTime now);

    /**
     * 根据用户ID删除全部进度（用户注销时用）
     */
    int deleteByUserId(Long userId);

    /**
     * 根据词条ID删除全部进度（词条删除时清理）
     */
    int deleteByWordId(Long wordId);
}
